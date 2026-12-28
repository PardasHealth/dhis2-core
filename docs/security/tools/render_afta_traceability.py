#!/usr/bin/env python3
"""Generate AFTA-only requirement/code/test/evidence traces; --check is read-only."""
import argparse
import csv
import hashlib
import io
import json
import re
from pathlib import Path

SECURITY = Path(__file__).resolve().parents[1]
ROOT = SECURITY.parents[1]
CHECKLIST = SECURITY / 'evidence/afta-selected-checklist-2026-11-07.json'
OUTPUT = SECURITY / 'common-criteria'


def require(condition, message):
    if not condition:
        raise ValueError(message)


def local(path):
    resolved = (ROOT / path).resolve()
    require(resolved.is_relative_to(ROOT), f'Path outside checkout: {path}')
    require(resolved.is_file(), f'Missing artifact: {path}')
    return resolved


def evidence_index():
    records = {}
    files = list((SECURITY / 'evidence').glob('afta-*.json'))
    files.extend((SECURITY / 'common-criteria/evidence').glob('afta-*.json'))
    for path in sorted(files):
        data = json.loads(path.read_text())
        commit = data.get('implementation_commit') or data.get('verification_commit')
        if not commit:
            continue
        require(re.fullmatch(r'[0-9a-f]{40}', commit), f'Invalid commit: {path}')
        require(commit not in records, f'Ambiguous evidence for {commit}')
        suites = data.get('suites', data.get('after_fix_suites', []))
        require(suites, f'No recorded test suites: {path}')
        tests = []
        drift = []
        unhashed = []
        hashes = data['source_sha256']
        for source, digest in hashes.items():
            # A historical build copy is reproducible only from its identical tracked resource.
            if '/target/classes/' in source:
                resource = source.replace('/target/classes/', '/src/main/resources/')
                require(hashes.get(resource) == digest, f'Unmatched generated resource: {source}')
                continue
            current = local(source)
            require(re.fullmatch(r'[0-9a-f]{64}', digest), f'Invalid hash: {source}')
            if hashlib.sha256(current.read_bytes()).hexdigest() != digest:
                drift.append(source)
            if '/src/test/java/' in source and source.endswith('.java'):
                tests.append(source)
        # Bind recorded class names to the exact test sources, rather than
        # treating a similarly named file or the presence of JSON as a pass.
        for suite in suites:
            class_path = suite['class'].replace('.', '/') + '.java'
            if not any(t.endswith('/' + class_path) for t in tests):
                matches = [p for p in (ROOT / 'dhis-2').rglob(class_path.rsplit('/', 1)[-1])
                           if p.as_posix().endswith('/src/test/java/' + class_path)]
                require(len(matches) == 1, f'Missing/ambiguous test {suite["class"]}: {path}')
                source = matches[0].relative_to(ROOT).as_posix()
                tests.append(source)
                unhashed.append(source)
            require(suite['tests'] > suite['skipped'] and
                    suite['failures'] == suite['errors'] == 0,
                    f'Record does not report executed passing cases: {path}')
        records[commit] = {
            'record': path.relative_to(ROOT).as_posix(),
            'tests': tests,
            'drift': drift,
            'unhashed': unhashed,
        }
    return records


def build(data, records):
    require([r['row'] for r in data['rows']] == list(range(1, 83)),
            'Expected the original 82 AFTA rows in source order')
    result = []
    for row in data['rows']:
        code = []
        for key in row['references']:
            ref = data['references'][key]
            if ref['repository'] == 'core':
                path = local(ref['path'])
                require(hashlib.sha256(path.read_bytes()).hexdigest() == ref['source_sha256'],
                        f'Checklist source changed; review before refreshing: {key}')
                lines = path.read_text().splitlines()
                require(0 < ref['line'] <= len(lines) and
                        ref['symbol'] in lines[ref['line'] - 1], f'Stale source anchor: {key}')
                code.append(f'{ref["path"]}#L{ref["line"]}')
            else:
                require(ref['repository'] == 'platform', f'Unknown repository: {key}')
                commit = data['baseline_platform_commit']
                code.append(f'https://github.com/PardasHealth/dhis2-platform/blob/'
                            f'{commit}/{ref["path"]}#L{ref["line"]}')
        traces, tests, evidence, drift, unhashed = set(), set(), set(), set(), set()
        followups = list(row.get('implementation_followups', []))
        if row.get('implementation_followup'):
            followups.append(row['implementation_followup'])
        verification = list(row.get('verification_followups', []))
        for followup in verification:
            require('verification_commit' in followup and not followup.get('implementation_commit'),
                    f'Verification must not declare implementation activity: row {row["row"]}')
        followups.extend(verification)
        for followup in followups:
            require(followup['full_requirement_closed'] is False,
                    f'Closure requires separate acceptance review: row {row["row"]}')
            trace = (OUTPUT / followup['trace']).relative_to(ROOT).as_posix()
            local(trace)
            traces.add(trace)
            commit = followup.get('implementation_commit') or followup['verification_commit']
            require(commit in records, f'Missing dated evidence for {commit}')
            record = records[commit]
            tests.update(record['tests'])
            evidence.add(record['record'])
            drift.update(record['drift'])
            unhashed.update(record['unhashed'])
        if row['duplicate_of_row']:
            original = data['rows'][row['duplicate_of_row'] - 1]
            require(not row['counted'] and row['key'] == original['key'] and
                    row['status'] == original['status'], 'Inconsistent duplicate')
        require(row['gap_and_acceptance'].strip(), f'Missing acceptance: row {row["row"]}')
        result.append({
            'row': row['row'], 'requirement': row['key'],
            'optional': row['optional'], 'counted': row['counted'],
            'duplicate_of_row': row['duplicate_of_row'] or '',
            'status': row['status'], 'reference_role': row['reference_role'],
            'code_or_boundary': '; '.join(code),
            'implementation_traces': '; '.join(sorted(traces)),
            'recorded_test_sources': '; '.join(sorted(tests)),
            'dated_evidence': '; '.join(sorted(evidence)),
            'evidence_currency': ('Historical record; changed sources require rerun'
                                  if drift else 'Recorded hashes match; suite-only tests may lack hashes')
                                 if evidence else 'No item-specific execution record linked',
            'changed_since_evidence': '; '.join(sorted(drift)),
            'test_sources_without_recorded_hash': '; '.join(sorted(unhashed)),
            'remaining_acceptance': row['gap_and_acceptance'],
        })
    return result


def link(path):
    target = path if path.startswith('https://') else '../../../' + path
    label = path.rsplit('/', 1)[-1].split('#')[0]
    return f'[{label}]({target})'


def fcs_locations(entry, platform=None):
    """Check core references everywhere and platform references when explicitly supplied."""
    external = 'dhis2-platform/'
    config = []
    for field in ('configuration_path', 'source_ranges'):
        for spec in entry[field].split(' | '):
            path, span = spec.rsplit(':', 1)
            first, last = map(int, span.split('-'))
            if path.startswith(external):
                if platform is None:
                    continue
                target = (platform / path[len(external):]).resolve()
                require(target.is_relative_to(platform.resolve()) and target.is_file(), spec)
            else:
                target = local(path)
            lines = target.read_text().splitlines()
            require(0 < first <= last <= len(lines), f'Invalid range {spec}')
            if field == 'configuration_path':
                config.extend(lines[first-1:last])
    if platform is not None or external not in entry['configuration_path']:
        for key in entry['properties'].split(', '):
            require(any(re.search(r'(?<![\w.])' + re.escape(key) + r'(?![\w.])', line)
                        for line in config), f'Unbound property {key}')
    for field in ('pending_selection', 'evidence'):
        filename, anchor = entry[field].split('#', 1)
        doc = local((OUTPUT / filename).relative_to(ROOT)).read_text()
        anchors = {re.sub(r'[^a-z0-9_ -]', '', h.lower()).replace(' ', '-')
                   for h in re.findall(r'^#+ (.+)$', doc, re.M)}
        require(anchor in anchors, f'Unknown evidence anchor {anchor}')
    require(entry['pending_selection'].endswith('#' + entry['selected_id'].lower().replace('.', '')),
            'Selection anchor mismatch')


def fcs_evidence(criteria, entries):
    expected = {c['id']: c for c in criteria if c['requirement'].startswith('FCS_')}
    by_id = {e['criterion_id']: e for e in entries}
    require(len(entries) == len(by_id) and by_id.keys() == expected.keys(),
            'Missing or duplicate FCS criterion')
    with (OUTPUT / 'afta-selected-requirements-review.csv').open() as source:
        supplied = {r['row']: r['supplied_line'] for r in csv.DictReader(source)}
    require(len({e['selected_id'] for e in entries}) == 16, 'Unexpected FCS scope')
    for cid, c in expected.items():
        e = by_id[cid]
        require(all(e.get(k) == c[k] for k in ('row', 'requirement', 'priority'))
                and e['acceptance'] == c['criterion']
                and e['requirement_page'] == f"requirements/{c['requirement']}.md",
                f'FCS selection mismatch for {cid}')
        require(e['status'] == 'FORMAL_APPROVAL_PENDING'
                and all(v and v.strip() for v in e.values()), f'Unsupported FCS evidence for {cid}')
        require(e['selected_id'] == c['requirement'].split('(')[0]
                and e['supplied_text'] == supplied[c['row']], f'Changed source wording for {cid}')
        fcs_locations(e)
        technical = 'NOT_VERIFIED' if int(c['row']) in (64, 77, 78, 79) else 'PARTIALLY_VERIFIED'
        require(e['verification_status'] == technical and e['formal_approval'] == 'PENDING'
                and e['external_verification'] == 'NOT_VERIFIED' and e['traceability'] == 'MAPPED'
                and e['implementation_status'] in ('PARTIALLY_IMPLEMENTED', 'EXTERNALLY_IMPLEMENTED'),
                f'Unsupported disposition for {cid}')
        ranges = e['source_ranges'].split(' | ')
        symbols = e['symbols'].split(' | ')
        modules = e['modules'].split(' | ')
        core = [v for v in ranges if v.startswith('dhis-2/')]
        require(len(core) == len(symbols) == len(modules) > 0, f'Source count for {cid}')
        for location, symbol, module in zip(core, symbols, modules):
            path, span = location.rsplit(':', 1)
            start, end = map(int, span.split('-'))
            lines = local(path).read_text().splitlines()
            clazz, method = symbol.rsplit('.', 1)
            require(path.endswith('/' + module + '/src/main/java/' + clazz.replace('.', '/') + '.java')
                    and 0 < start < end <= len(lines) and method + '(' in lines[start-1]
                    and lines[end-1] == '  }', f'Invalid source binding for {cid}')
        for target in e['test_sources'].split(' | '):
            path, _, symbol = target.partition('#')
            contents = local(path).read_text()
            if symbol:
                clazz, method = symbol.rsplit('.', 1)
                require(path.endswith('/' + clazz + '.java') and ' ' + method + '(' in contents,
                        f'Invalid test binding for {cid}')
        for field in ('configuration', 'verification'):
            local((OUTPUT / e[field]).relative_to(ROOT))
    return by_id


def criterion_pages(rows):
    """Join stable criterion IDs to the existing selection, retaining row 81 as an alias."""
    data = json.loads(CHECKLIST.read_text())
    pages = {}
    seen = set()
    backlog = ['# Deferred criteria', '']
    blockers = ['# Blockers', '', '[Hosted CI evidence](ci-2026-12-14.md) applies to all HIGH criteria.', '', 'Resolve each listed prerequisite before claiming coverage. '
                'Missing evidence does not establish that functionality is absent.', '']
    with (OUTPUT / 'acceptance.csv').open() as source:
        criteria = list(csv.DictReader(source))
    with (OUTPUT / 'FCS-traceability-matrix.csv').open() as source:
        fcs = fcs_evidence(criteria, list(csv.DictReader(source)))
    fau = [c for c in criteria if c['requirement'].startswith('FAU_')]
    with (OUTPUT / 'evidence/fau-verification.csv').open() as source:
        coverage = list(csv.DictReader(source))
    by_id = {entry['id']: entry for entry in coverage}
    require(len(coverage) == len(by_id) == len(fau) and
            set(by_id) == {c['id'] for c in fau}, 'Missing or duplicate FAU verification entry')
    if fau and all(c['priority'] == 'HIGH' for c in fau):
        backlog.extend([f"FAU has {len(fau)} HIGH criteria and no MEDIUM or LOW deferrals.", ""])
    checks = {}
    with (OUTPUT / 'evidence/service-regressions-2026-12-14.csv').open() as source:
        for check in csv.DictReader(source):
            path = local(check['source'])
            require(path.as_posix().endswith(check['class'].replace('.', '/') + '.java'),
                    f'Wrong test path {path}')
            for cid in check['related_criteria'].split():
                checks.setdefault(cid, []).append(check['class'].split('.')[-1])
    # New bounded controls must be discoverable in both implementation and tests.
    local_runs = {}
    for record in sorted((OUTPUT / 'evidence').glob('afta-*.json')):
        detail = json.loads(record.read_text())
        paths = detail['source_sha256']
        for cid in detail.get('criteria', []):
            if cid in by_id:
                local_runs.setdefault(cid, []).append(
                    f"[{record.stem.removeprefix('afta-')}](../evidence/{record.name})")
            require(any(c['id'] == cid and c['priority'] == 'HIGH' for c in criteria),
                    f'Unknown or deferred implemented criterion {cid}')
            for tree in ('/src/main/java/', '/src/test/java/'):
                require(any(tree in path and cid in local(path).read_text() for path in paths),
                        f'Missing {tree} trace for {cid}')
    for row, item in zip(rows, data['rows'], strict=True):
        number = row['duplicate_of_row'] or row['row']
        key = row['requirement']
        name = 'requirements/' + key.replace('/', '-') + '.md'
        entries = [c for c in criteria if int(c['row']) == number]
        require(entries, f'Missing criteria for {key}')
        row['criterion_page'] = name
        row['criteria'] = '; '.join(c['id'] + ' ' + c['priority'] + ' ' + c['status']
                                    for c in entries)
        if row['duplicate_of_row']:
            continue
        lines = [f"# {key} — {item['topic']}", '',
                 f"Selected row {number}. {item['status']}. Full compliance remains open.",
                 '', '## Obligations and implementation boundary', '',
                 'These project criteria are provisional where normative text or parameters '
                 'are missing. See [source provenance](../afta-source-provenance.md).', '',
                 item['observation'], '', '## Acceptance and residual risk', '',
                 item['gap_and_acceptance'], '']
        for c in entries:
            cid = c['id']
            require(cid not in seen and c['requirement'] == key and
                    re.fullmatch(re.escape(key) + r'-AC-\d{3}', cid), f'Invalid ID {cid}')
            seen.add(cid)
            priority, status = c['priority'], c['status']
            require(priority in ('HIGH', 'MEDIUM', 'LOW'), cid)
            if priority != 'HIGH':
                require(status == 'Deferred – ' + priority.title(), cid)
                backlog.extend([f"- [{cid}]({name}) **{priority}** {c['criterion']} {c['rationale']}"])
            if status == 'Blocked':
                blockers.append(f"- [{cid}]({name}) {c['criterion']}")
            if cid in checks:
                lines.extend(['[Local regression evidence](../ci-2026-12-14.md) — ' +
                              ', '.join(checks[cid]), ''])
            trace = c['evidence']
            for target in re.findall(r'\]\(([^)#]+)', trace):
                local((OUTPUT / target).relative_to(ROOT))
            lines.extend([f"### {cid} · {priority} · {status}", '', c['criterion'], '',
                          c['rationale'], '', trace.replace('](', '](../'), ''])
            if cid in fcs:
                entry = fcs[cid]
                lines.extend([
                    f"**{entry['implementation_status']} · {entry['verification_status']}** · {entry['local_result']}.",
                    '', f"- [Provisional selection](../{entry['pending_selection']}) · Formal approval pending · Deployment unverified",
                    f"- Supplied wording — {entry['supplied_text']}",
                    f"- [Source ranges, tests and commits](../FCS-traceability-matrix.csv) — {cid}",
                    '', f"- Boundary — {entry['implementation']}",
                    f"- [Configuration](../{entry['configuration']}) — {entry['properties']}",
                    f"- [Verification](../{entry['verification']}) — {entry['tests']}",
                    f"- Remaining — {entry['remaining']}", ''])
            if cid in by_id:
                if cid in local_runs:
                    lines.extend(['Local source and test evidence — ' + ', '.join(local_runs[cid]), ''])
                detail = by_id[cid]
                require(all(value and value.strip() for value in detail.values()), cid)
                require((status == 'Implemented') == detail['remaining_code'].startswith('None identified'),
                        f'Implementation status conflicts with remaining work for {cid}')
                lines.extend([
                    f"- **Existing control** — {detail['implementation']}",
                    f"- **Remaining code** — {detail['remaining_code']}",
                    f"- **Missing local tests** — {detail['missing_local_tests']}",
                    "- **Hosted CI** — No verified security workflow run on the delivery SHA. "
                    "[Access limitation](../ci-2026-12-14.md).",
                    f"- **External evidence** — {detail['external_evidence']}",
                    f"- **Implementation blocker** — {detail['implementation_blocker']}", ''])
        lines.extend(['## Source and verification', '',
                      'The following references are candidates or boundaries until verified. '
                      'Unlinked methods, tests, configuration and deployment evidence remain open.', ''])
        for ref in item['references']:
            entry = data['references'][ref]
            lines.append(f"- {entry['repository']} `{entry['path']}` — `{entry['symbol'].strip()}`")
        lines.extend(['', '### Changes and checks', ''])
        for follow in (item.get('implementation_followups', []) +
                       ([item['implementation_followup']] if item.get('implementation_followup') else []) +
                       item.get('verification_followups', [])):
            commit = follow.get('implementation_commit') or follow['verification_commit']
            lines.append(f"- [`{commit[:10]}`](https://github.com/PardasHealth/dhis2-core/commit/{commit}) "
                         f"[{follow['trace']}](../{follow['trace']})")
        currency = row['evidence_currency']
        if key.startswith(('FAU_', 'FCS_')) and currency == 'No item-specific execution record linked':
            currency = 'The baseline checklist has no linked run. See the criterion evidence above'
        lines.extend(['', currency + '. See the [matrix](../afta-requirement-traceability.md) '
                      'for exact test paths and dated evidence. No current CI pass or PR inferred.', ''])
        pages[name] = '\n'.join(lines)
    require(set(checks) <= seen, 'Unknown regression criterion')
    require(len(seen) == len(criteria), 'Orphan criterion')
    pages['DEFERRED_BACKLOG.md'] = '\n'.join(backlog) + '\n'
    pages['BLOCKERS.md'] = '\n'.join(blockers) + '\n'
    return pages


def render(rows):
    pages = criterion_pages(rows)
    stream = io.StringIO(newline='')
    writer = csv.DictWriter(stream, fieldnames=list(rows[0]), lineterminator='\n')
    writer.writeheader()
    writer.writerows(rows)
    md = [
        '# Selected AFTA requirement traceability\n\n',
        'Scope: the original 82 checklist rows only, preserving the duplicate and three '
        'optional entries. Status and acceptance come from the selected checklist; '
        'this register does not change fit percentages or close requirements.\n\n',
        'Each row links code or boundary references, recorded implementation follow-ups, '
        'test sources and dated execution evidence where explicitly linked. '
        'An empty test/evidence field is an open mapping, not proof that no tests exist. '
        'Unresolved definitions retain boundary references only.\n\n',
        'Evidence is historical. Hash differences are listed in the '
        '[CSV](afta-requirement-traceability.csv) and require review and rerunning affected '
        'tests before asserting current behavior. The CSV also lists suite test sources '
        'whose hashes were not captured by the dated record. Matching hashes do not prove a new run, '
        'production acceptance or full clause coverage. Shared suites are not added '
        'together as independent passes.\n\n',
        'Regenerate: `python3 docs/security/tools/render_afta_traceability.py`. '
        'Validate without writing: add `--check`. The validator checks source hashes, '
        'anchors, test-class paths, dated record links and generated consistency.\n\n',
        '| Row / requirement | Status / reference role | Code or boundary | '
        'Follow-up / dated record | Recorded tests | Evidence currency | Remaining acceptance |\n',
        '| --- | --- | --- | --- | --- | --- | --- |\n',
    ]
    for row in rows:
        label = f'{row["row"]}. `{row["requirement"]}`'
        if row['optional']:
            label += ' (optional)'
        if row['duplicate_of_row']:
            label += f' (duplicate of {row["duplicate_of_row"]})'
        def links(field):
            return '<br>'.join(link(p) for p in row[field].split('; ') if p)
        label = f'[{label}]({row["criterion_page"]})'
        fields = [label, row['status'] + '<br>' + row['reference_role'],
                  links('code_or_boundary'),
                  '<br>'.join(filter(None, [links('implementation_traces'), links('dated_evidence')])),
                  links('recorded_test_sources') or 'Not linked', row['evidence_currency'],
                  row['remaining_acceptance']]
        md.append('| ' + ' | '.join(f.replace('|', '\\|').replace('\n', ' ') for f in fields) + ' |\n')
    return {**pages, 'afta-requirement-traceability.csv': stream.getvalue(),
            'afta-requirement-traceability.md': ''.join(md)}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    parser.add_argument('--platform', type=Path, help='Validate FCS bindings against a sibling platform checkout')
    args = parser.parse_args()
    if args.platform:
        with (OUTPUT / 'FCS-traceability-matrix.csv').open() as source:
            for entry in csv.DictReader(source):
                fcs_locations(entry, args.platform)
        print('Checked FCS core and platform references')
    rows = build(json.loads(CHECKLIST.read_text()), evidence_index())
    for name, content in render(rows).items():
        path = OUTPUT / name
        if args.check:
            require(path.is_file() and path.read_text() == content, f'Regenerate {path}')
        else:
            path.parent.mkdir(exist_ok=True)
            path.write_text(content)
    print(f'Validated {len(rows)} AFTA rows; '
          f'{sum(bool(r["dated_evidence"]) for r in rows)} have explicitly linked follow-up records. '
          'No full requirement closure asserted.')


if __name__ == '__main__':
    main()
