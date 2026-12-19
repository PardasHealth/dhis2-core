/*
 * Copyright (c) 2004-2022, University of Oslo
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 * list of conditions and the following disclaimer.
 *
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 * this list of conditions and the following disclaimer in the documentation
 * and/or other materials provided with the distribution.
 *
 * 3. Neither the name of the copyright holder nor the names of its contributors 
 * may be used to endorse or promote products derived from this software without
 * specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON
 * ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package org.hisp.dhis.datavalue.hibernate;

import jakarta.persistence.EntityManager;
import java.util.Date;
import java.util.List;
import java.util.Set;
import javax.annotation.CheckForNull;
import javax.annotation.Nonnull;
import org.hisp.dhis.common.UID;
import org.hisp.dhis.common.input.PagedParams;
import org.hisp.dhis.datavalue.DataValueChangelog;
import org.hisp.dhis.datavalue.DataValueChangelogEntry;
import org.hisp.dhis.datavalue.DataValueChangelogQueryParams;
import org.hisp.dhis.datavalue.DataValueChangelogStore;
import org.hisp.dhis.datavalue.DataValueChangelogType;
import org.hisp.dhis.datavalue.DataValueKey;
import org.hisp.dhis.datavalue.DataValueQueryParams;
import org.hisp.dhis.hibernate.HibernateGenericStore;
import org.hisp.dhis.period.Period;
import org.hisp.dhis.sql.NativeSQL;
import org.hisp.dhis.sql.QueryBuilder;
import org.hisp.dhis.sql.SQL;
import org.hisp.dhis.user.CurrentUserUtil;
import org.intellij.lang.annotations.Language;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * @author Quang Nguyen
 * @author Halvdan Hoem Grelland
 */
@Repository
public class HibernateDataValueChangelogStore extends HibernateGenericStore<DataValueChangelog>
    implements DataValueChangelogStore {

  public HibernateDataValueChangelogStore(
      EntityManager entityManager, JdbcTemplate jdbcTemplate, ApplicationEventPublisher publisher) {
    super(entityManager, jdbcTemplate, publisher, DataValueChangelog.class, false);
  }

  @Override
  public void deleteByOrgUnit(@Nonnull UID orgUnit) {
    String sql =
        """
      DELETE FROM datavalueaudit dva
      WHERE dva.organisationunitid = (SELECT ou.organisationunitid FROM organisationunit ou WHERE ou.uid = :ou)""";

    nativeSynchronizedQuery(sql).setParameter("ou", orgUnit.getValue()).executeUpdate();
  }

  @Override
  public void deleteByDataElement(@Nonnull UID dataElement) {
    String sql =
        """
      DELETE FROM datavalueaudit dva
      WHERE dva.dataelementid = (SELECT de.dataelementid FROM dataelement de WHERE de.uid = :de)""";

    nativeSynchronizedQuery(sql).setParameter("de", dataElement.getValue()).executeUpdate();
  }

  @Override
  public void deleteByOptionCombo(@Nonnull UID categoryOptionCombo) {
    String sql =
        """
        DELETE FROM datavalueaudit dva
        WHERE dva.categoryoptioncomboid = (SELECT categoryoptioncomboid FROM categoryoptioncombo WHERE uid = :coc)
           OR dva.attributeoptioncomboid = (SELECT categoryoptioncomboid FROM categoryoptioncombo WHERE uid = :coc);""";
    nativeSynchronizedQuery(sql)
        .setParameter("coc", categoryOptionCombo.getValue())
        .executeUpdate();
  }

  @Override
  public List<DataValueChangelog> getEntries(DataValueChangelogQueryParams params) {
    QueryBuilder query = readableEntries(params);
    return query == null ? List.of() : query.stream(DataValueChangelog.class).toList();
  }

  @Override
  public int countEntries(DataValueChangelogQueryParams params) {
    QueryBuilder query = readableEntries(params);
    return query == null ? 0 : query.count();
  }

  // FAU_SAR.1.1-AC-001, FAU_SAR.2.1-AC-001, FAU_SAR.3.1-AC-001.
  // FDP_ACC.1.1-AC-001, FDP_ACF.1.2-AC-001. Restrict before counting and paging.
  @CheckForNull
  private QueryBuilder readableEntries(DataValueChangelogQueryParams params) {
    SQL.QueryAPI api = NativeSQL.of(getSession());
    ReviewScope scope = reviewScope(api, params.cc());
    return scope == null ? null : createEntriesQuery(params, api, scope);
  }

  private record ReviewScope(Set<String> roots, @CheckForNull long[] allowed) {
    private static final ReviewScope UNRESTRICTED = new ReviewScope(Set.of(), null);
    private static final String FILTER =
        """
        AND EXISTS (
          SELECT 1 FROM organisationunit parent
          JOIN organisationunit child ON child.organisationunitid = dva.organisationunitid
          WHERE parent.uid = ANY(:reviewRoots)
            AND (child.organisationunitid = parent.organisationunitid
              OR child.path LIKE parent.path || '/%'))
        AND EXISTS (SELECT 1 FROM unnest(CAST(:reviewAoc AS bigint[])) a(id)
                    WHERE a.id = dva.attributeoptioncomboid)
        """;

    QueryBuilder query(String sql, SQL.QueryAPI api) {
      if (this == UNRESTRICTED) return SQL.of(sql.replace("/* review scope */", ""), api);
      return SQL.of(sql.replace("/* review scope */", FILTER), api)
          .setParameter("reviewRoots", roots, java.util.function.Function.identity())
          .setParameter("reviewAoc", allowed);
    }
  }

  @CheckForNull
  private static ReviewScope reviewScope(SQL.QueryAPI api, @CheckForNull UID aoc) {
    var user = CurrentUserUtil.getCurrentUserDetails();
    if (user.isSuper()) return ReviewScope.UNRESTRICTED;
    Set<String> roots = user.getUserOrgUnitIds();
    if (roots == null || roots.isEmpty() || roots.stream().anyMatch(java.util.Objects::isNull))
      return null;
    long[] allowed =
        HibernateDataExportStore.getAllowedAocIds(api, user, aoc == null ? null : List.of(aoc));
    return allowed.length == 0 ? null : new ReviewScope(roots, allowed);
  }

  static QueryBuilder createEntriesQuery(DataValueChangelogQueryParams params, SQL.QueryAPI api) {
    return createEntriesQuery(params, api, ReviewScope.UNRESTRICTED);
  }

  // FAU_SAR.3.1-AC-001. Bulk changes can share a timestamp across page boundaries.
  private static QueryBuilder createEntriesQuery(
      DataValueChangelogQueryParams params, SQL.QueryAPI api, ReviewScope scope) {
    String sql =
        """
      SELECT *
      FROM datavalueaudit dva
      JOIN period pe ON dva.periodid = pe.periodid
      JOIN dataelement de ON dva.dataelementid = de.dataelementid
      JOIN organisationunit ou ON dva.organisationunitid = ou.organisationunitid
      JOIN datasetelement dse ON dva.dataelementid = dse.dataelementid
      JOIN dataset ds ON dse.datasetid = ds.datasetid
      WHERE 1=1 -- below filters might be erased...
        /* review scope */
        AND dva.audittype = ANY(:types)
        AND dva.categoryoptioncomboid = (SELECT coc.categoryoptioncomboid FROM categoryoptioncombo coc WHERE coc.uid = :coc)
        AND dva.attributeoptioncomboid = (SELECT aoc.categoryoptioncomboid FROM categoryoptioncombo aoc WHERE aoc.uid = :aoc)
        AND ds.uid = ANY(:ds)
        AND de.uid = ANY(:de)
        AND ou.uid = ANY(:ou)
        AND pe.iso = ANY(:pe)
      ORDER BY dva.created DESC, dva.datavalueauditid DESC""";

    PagedParams paged = params.paged();
    return scope.query(sql, api)
        .setParameter("types", params.type(), DataValueChangelogType::name)
        .setParameter("pe", params.pe(), Period::getIsoDate)
        .setParameter("ds", params.ds())
        .setParameter("de", params.de())
        .setParameter("ou", params.ou())
        .setParameter("coc", params.co())
        .setParameter("aoc", params.cc())
        .setOffset(paged.isPaged() ? paged.offset() : null)
        .setLimit(paged.isPaged() ? paged.pageSize() : null)
        .eraseNullParameterLines()
        .useEqualsOverInForParameters("types", "ds", "de", "ou", "pe")
        .eraseNullParameterJoinLine("de", "de")
        .eraseNullParameterJoinLine("ou", "ou")
        .eraseNullParameterJoinLine("pe", "pe")
        .eraseNullParameterJoinLine("dse", "ds")
        .eraseNullParameterJoinLine("ds", "ds");
  }

  @Override
  public List<DataValueChangelogEntry> getEntries(@Nonnull DataValueQueryParams params) {
    String aoc = getCategoryOptionComboIdByComboAndOptions(params.getCc(), params.getCp());
    return getEntries(
        new DataValueKey(
            UID.of(params.getDe()),
            UID.of(params.getOu()),
            UID.ofNullable(params.getCo()),
            UID.ofNullable(aoc),
            Period.of(params.getPe())));
  }

  @Override
  public List<DataValueChangelogEntry> getEntries(@Nonnull DataValueKey key) {
    SQL.QueryAPI api = NativeSQL.of(getSession());
    ReviewScope scope = reviewScope(api, key.attributeOptionCombo());
    if (scope == null) return List.of();
    @Language("sql")
    String sql =
        """
        SELECT
            de.uid AS de, pe.iso, ou.uid AS ou, coc.uid AS coc, aoc.uid AS aoc, dva.value, dva.modifiedby, dva.created, dva.audittype
        FROM datavalueaudit dva
        JOIN dataelement de ON dva.dataelementid = de.dataelementid
        JOIN period pe ON dva.periodid = pe.periodid
        JOIN organisationunit ou ON dva.organisationunitid = ou.organisationunitid
        JOIN categoryoptioncombo coc ON dva.categoryoptioncomboid = coc.categoryoptioncomboid
        JOIN categoryoptioncombo aoc ON dva.attributeoptioncomboid = aoc.categoryoptioncomboid
        WHERE -- allow for erasure
                de.uid = :de
            /* review scope */
            AND ou.uid = :ou
            AND pe.iso = :iso
            AND (cast(:coc as text) IS NOT NULL AND coc.uid = :coc OR :coc IS NULL AND coc.name = 'default')
            AND (cast(:aoc as text) IS NOT NULL AND aoc.uid = :aoc OR :aoc IS NULL AND aoc.name = 'default')
        ORDER BY dva.created DESC, dva.datavalueauditid DESC""";
    return scope.query(sql, api)
        .setParameter("de", key.dataElement())
        .setParameter("ou", key.orgUnit())
        .setParameter("iso", key.period().getIsoDate())
        .eraseNullParameterLines()
        .setParameter("coc", key.categoryOptionCombo())
        .setParameter("aoc", key.attributeOptionCombo())
        .stream()
        .map(HibernateDataValueChangelogStore::toEntry)
        .toList();
  }

  @CheckForNull
  private String getCategoryOptionComboIdByComboAndOptions(
      String categoryCombo, String categoryOptions) {
    if (categoryCombo == null && categoryOptions == null) return null;
    if (categoryCombo == null || categoryOptions == null)
      throw new IllegalArgumentException("CC and COs must either both be null or defined");
    String sql =
        """
        WITH
        co_ids AS ( SELECT categoryoptionid FROM categoryoption WHERE uid IN (:cos)),
        coc_ids AS (
            SELECT coc_co.categoryoptioncomboid
            FROM categorycombos_optioncombos coc_cc
                     JOIN categoryoptioncombos_categoryoptions coc_co ON coc_cc.categoryoptioncomboid = coc_co.categoryoptioncomboid
            WHERE coc_cc.categorycomboid = (SELECT cc.categorycomboid FROM categorycombo cc WHERE cc.uid = :cc)
              AND coc_co.categoryoptionid IN (SELECT categoryoptionid FROM co_ids)
            GROUP BY coc_co.categoryoptioncomboid
            HAVING COUNT(*) = (SELECT COUNT(*) FROM co_ids)
        )
        SELECT coc.uid
        FROM coc_ids ids
        JOIN public.categoryoptioncombo coc ON ids.categoryoptioncomboid = coc.categoryoptioncomboid""";
    @SuppressWarnings("unchecked")
    Object aocId =
        getSingleResult(
            getSession()
                .createNativeQuery(sql)
                .setParameter("cc", categoryCombo)
                .setParameterList("cos", categoryOptions.split(";")));
    return aocId instanceof String s ? s : null;
  }

  private static DataValueChangelogEntry toEntry(Object[] row) {
    return new DataValueChangelogEntry(
        (String) row[0],
        (String) row[1],
        (String) row[2],
        (String) row[3],
        (String) row[4],
        (String) row[5],
        (String) row[6],
        (Date) row[7],
        DataValueChangelogType.valueOf((String) row[8]));
  }

  @Override
  public void enableAudit() {
    String sql =
        """
      DO $$
      BEGIN
          IF NOT EXISTS (
              SELECT 1 FROM pg_trigger
              WHERE tgname = 'trg_datavalue_audit'
              AND tgrelid = to_regclass('datavalue')
          ) THEN
              CREATE TRIGGER trg_datavalue_audit
                  AFTER INSERT OR UPDATE ON datavalue
                  FOR EACH ROW
                  EXECUTE FUNCTION log_datavalue_audit();
          END IF;
      END;
      $$""";
    // DDL, not entity persistence, so it skips Hibernate and its cache invalidation
    jdbcTemplate.execute(sql);
  }

  @Override
  public void disableAudit() {
    String sql =
        """
      DROP TRIGGER IF EXISTS trg_datavalue_audit ON datavalue""";
    // DDL, not entity persistence, so it skips Hibernate and its cache invalidation
    jdbcTemplate.execute(sql);
  }
}
