# FCS decisions still needed

|Rows | Priority | Missing input and next verification |
|---|---|---|
|13–14, 65|HIGH|Target owner must bind each COP iteration to operation, algorithm, mode, size, standard and provider. Run matching vectors, negative cases and migration checks.|
|67–69|HIGH|Obtain HTTPS clauses. Exercise deployed redirects, route isolation, certificate chain and application paths.|
|70–73|HIGH|Obtain client clauses and endpoint inventory. Reconcile broker results with each selected version, cipher, identity and failure rule across clients.|
|74–76|HIGH|Obtain server clauses and actual edge configuration. Capture positive and rejected handshakes including key exchange and chain validation.|
|77–79|HIGH|Resolve each client-authentication clause. If required, verify trusted, absent, untrusted, expired and revoked client certificates at the edge.|
|63|MEDIUM|Optional generation has partial evidence. Establish approved randomness, generation, custody, permissions, restart and rotation on disposable infrastructure.|
|64|MEDIUM|Resolve CKM.4.1 edition mismatch. Specify destruction triggers and methods including backups and media. Do not substitute CKM.6 or erase live keys.|
|66|LOW|Optional fourth operation needs a selection decision and the same inputs as the primary operations.|

Priorities follow acceptance.csv. No severity inferred from missing documentation.
See [changes](FCS-remediation-report.md) for the two HIGH implementation issues addressed.
