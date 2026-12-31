# Phase 3.5 · Dependency decisions · 2026-12-31

[Review record](phase-3.5.md) · [CI comparison](../../scripts/ci/check-dependencies.sh)

OSV-Scanner 2.8.1 at `1169d33` found 121 Maven and 94 frontend manifest, package and advisory combinations. Root npm had zero. The older report counted 214 total. Counts are snapshots. The old count alone cannot identify a particular changed advisory. The table deduplicates versions under the same package as CI does.

**Remediated by update.** Every combination below except the JJWT row disappeared in the candidate comparison. Update even where invocation depends on a feature we do not currently use. This avoids relying on permanent non-use of vulnerable functionality.

- Spring Boot 4.2.1 manages servlet parsing and routing, security filters, mail, persistence, network clients, JSON, logging and template dependencies. These sit on request, database, log or worker boundaries. Retest migrations, provider callbacks, TLS, error responses, Redis and outbox behavior as a unit.
- Next 16.5.3 and Axios 1.23.0 cover server rendering, request handling and client transport. The lock also moves sharp to 0.35.6. Zod 4.6.7 and its compatible resolver handle form validation. Retest browser behavior and the production build before rollout.
- Refresh affected transitive lint and build packages, including minimatch. Only run repository tooling on trusted inputs in isolated runners. The npm audits on both candidate locks returned zero. Do not infer safety of native binaries or deployment images from a lockfile.

**One mitigated finding remains.** [GHSA-j78m-9g88-c867](https://osv.dev/vulnerability/GHSA-j78m-9g88-c867) affects JJWT encrypted-token decompression. The scan identified no fixed version. RideConnect issues compact signed tokens only. [JwtService](../../backend/src/main/java/com/example/RideConnect/infrastructure/security/jwt/JwtService.java) rejects inputs over 2,048 characters or outside the three-part format before library dispatch, clears compression support and limits algorithms. [SecuritySettingsTest](../../backend/src/test/java/com/example/RideConnect/common/config/SecuritySettingsTest.java) verifies rejection of the unsupported form and size, purpose separation and valid round trips. No suppression added. Keep monitoring and upgrade when patched. Reopen as a blocker if token handling changes or a reachable path is identified.

**Maintenance.** Proposed owner is the maintainer. Review new advisories on discovery and repeat the full inventory before release. Block integration for reachable compromise of credentials, permissions or sensitive data and unbounded remotely triggered resource exhaustion until fixed or demonstrably contained. Recheck mitigations within seven days and at every dependency change. Review lower-impact residuals within 30 days. Include container images, native libraries, CI tools, hosted services and resolved runtime SBOM in production review.

## Baseline inventory

| Package | Baseline versions | OSV IDs |
| --- | --- | --- |
| @babel/core | 7.29.0 | GHSA-4x5r-pxfx-6jf8 |
| axios | 1.16.1 | GHSA-26pv-57r2-4g6r, GHSA-3pq3-5fj3-cg6v, GHSA-42h9-826w-cgv3, GHSA-44g4-m2mj-wpvx, GHSA-4hqw-qxg8-jxx2, GHSA-542g-h47m-68v8, GHSA-6746-99mh-37fc, GHSA-7q8q-rj6j-mhjq, GHSA-9fr6-4gfg-395g, GHSA-c29m-xwm3-cm6r, GHSA-f4gw-2p7v-4548, GHSA-gcfj-64vw-6mp9, GHSA-hcpx-6fm6-wx23, GHSA-j8rh-479h-cp32, GHSA-jqh4-m9w3-8hp9, GHSA-m8m8-qj5v-23w3, GHSA-mghh-pgcx-3jjj, GHSA-mmx7-hfxf-jppx, GHSA-mwf2-3pr3-8698, GHSA-pmv8-rq9r-6j72, GHSA-vh66-26gq-q6x8, GHSA-x97p-jq2g-jp4f, GHSA-xj6q-8x83-jv6g |
| baseline-browser-mapping | 2.10.31 | GHSA-w5vr-8v7q-w6rv |
| brace-expansion | 1.1.14, 5.0.6 | GHSA-3jxr-9vmj-r5cp, GHSA-6j4f-fj2g-mc7p, GHSA-mh99-v99m-4gvg, GHSA-q2hr-2g5m-vwhr, GHSA-qhr7-859c-m2p7, GHSA-rgw5-rvv9-x895 |
| browserslist | 4.28.2 | GHSA-73wf-gq98-2v4g, GHSA-c83g-rgw3-j3cx |
| ch.qos.logback:logback-core | 1.5.32 | GHSA-jhq6-gfmj-v8fx, GHSA-p47f-322f-whfh |
| com.fasterxml.jackson.core:jackson-core | 2.21.2 | GHSA-7hhh-6rmp-j9qf, GHSA-p6pp-m3f8-5c89, GHSA-r7wm-3cxj-wff9 |
| com.fasterxml.jackson.core:jackson-databind | 2.21.2 | GHSA-3pjw-73gf-8qr5, GHSA-5gvw-p9qm-jgwh, GHSA-5hh8-q8hv-fr38, GHSA-5jmj-h7xm-6q6v, GHSA-9fxm-vc8v-hj55, GHSA-cxp5-3px4-pw24, GHSA-gx83-3vf8-gh7j, GHSA-hgj6-7826-r7m5, GHSA-j3rv-43j4-c7qm, GHSA-mhm7-754m-9p8w, GHSA-q4xh-88c3-wmh7, GHSA-rcqc-6cw3-h962, GHSA-rmj7-2vxq-3g9f, GHSA-vvgp-rfg2-7rr6, GHSA-wjgm-6hv5-3cvf, GHSA-wv8q-qhhj-9h54 |
| cross-spawn | 7.0.6 | GHSA-ghv9-86vm-4v8m, GHSA-m6qr-m48x-3xhh, GHSA-w3gc-668g-rf8f |
| follow-redirects | 1.16.0 | GHSA-8r9p-f939-6h3c, GHSA-mrwp-f3q8-3g9p, GHSA-q3jh-wrc6-jgq8 |
| form-data | 4.0.5 | GHSA-hmw2-7cc7-3qxx |
| io.jsonwebtoken:jjwt-impl | 0.13.0 | GHSA-j78m-9g88-c867 |
| io.netty:netty-codec-dns | 4.2.12.Final | GHSA-cm33-6792-r9fm, GHSA-mfg7-5gfp-c4w3 |
| io.netty:netty-handler | 4.2.12.Final | GHSA-3qp7-7mw8-wx86, GHSA-c4c3-7fpv-j4q5, GHSA-c653-97m9-rcg9, GHSA-fccg-mwvh-qqg4, GHSA-x4gw-5cx5-pgmh |
| io.netty:netty-resolver-dns | 4.2.12.Final | GHSA-5pvg-856g-cp85, GHSA-676x-f7gg-47vc, GHSA-xmv7-r254-6q78 |
| io.projectreactor:reactor-core | 3.8.4 | GHSA-5jp2-w3vg-5w3x, GHSA-p9xf-3946-vr35 |
| js-yaml | 4.1.1 | GHSA-2883-xcg3-v3hh, GHSA-2xrw-5p2q-h55j, GHSA-52cp-r559-cp3m, GHSA-5p4m-2wfm-xmqj, GHSA-h67p-54hq-rp68 |
| minimatch | 10.2.5 | GHSA-c859-jr93-m5j4, GHSA-g3hv-75wg-m249 |
| next | 16.2.4 | GHSA-2464-fhr4-w9xw, GHSA-267c-6grr-h53f, GHSA-26hh-7cqf-hhc6, GHSA-2xp9-vwfh-vxw4, GHSA-36qx-fr4f-26g5, GHSA-39w2-rjm5-chcv, GHSA-3g8h-86w9-wvmq, GHSA-4633-3j49-mh5q, GHSA-492v-c6pp-mqqv, GHSA-4c39-4ccg-62r3, GHSA-4jqv-mc3x-m676, GHSA-673q-mjm6-r5xr, GHSA-68g3-v927-f742, GHSA-6gpp-xcg3-4w24, GHSA-7qx7-33qx-rqx2, GHSA-89xv-2m56-2m9x, GHSA-8h8q-6873-q5fj, GHSA-955p-x3mx-jcvp, GHSA-c4j6-fc7j-m34r, GHSA-cjq9-62q9-8jv4, GHSA-f3mh-rxg3-f5g2, GHSA-f87g-xv8r-7p7x, GHSA-ffhc-5mcf-pf4q, GHSA-gx5p-jg67-6x7h, GHSA-h64f-5h5j-jqjh, GHSA-m99w-x7hq-7vfj, GHSA-mcj8-r9mp-w47p, GHSA-mg66-mrh9-m8jx, GHSA-p293-qw3h-jr36, GHSA-p3m5-59mp-jv5r, GHSA-p9j2-gv94-2wf4, GHSA-pc58-hwjq-p385, GHSA-q8wf-6r8g-63ch, GHSA-rhh4-g77r-r9qj, GHSA-vc7v-qv4w-wrv8, GHSA-vcvr-r3jv-pc5j, GHSA-vfv6-92ff-j949, GHSA-wfc6-r584-vfw7 |
| org.apache.logging.log4j:log4j-api | 2.25.3 | GHSA-qv9r-c865-cp47 |
| org.apache.tomcat.embed:tomcat-embed-core | 11.0.20 | GHSA-5m62-pw8w-7w9f, GHSA-5mp6-jrq3-r938, GHSA-5v3h-fjv2-54fg, GHSA-9m89-8frq-c98c, GHSA-9xv2-5v5q-p794, GHSA-f525-44xv-f2qj, GHSA-fv25-8xcx-gqjc, GHSA-gcx9-497g-6cp6, GHSA-gx5v-xp9w-j4cg, GHSA-h3x4-894j-xpx5, GHSA-h6fc-48rj-7qqh, GHSA-h792-v28v-ppgr, GHSA-hjgg-fgrg-v37h, GHSA-mqg3-r7h5-24x4, GHSA-r29c-68gh-xp6x, GHSA-rv64-5gf8-9qq8, GHSA-x4m4-345f-5h5g |
| org.postgresql:postgresql | 42.7.10 | GHSA-98qh-xjc8-98pq, GHSA-j92g-9f8w-j867 |
| org.springframework.boot:spring-boot | 4.0.5 | GHSA-8v8j-3hxp-93wr, GHSA-wwpq-f5c3-7hvx |
| org.springframework.boot:spring-boot-autoconfigure | 4.0.5 | GHSA-ggg2-9786-hwc8 |
| org.springframework.boot:spring-boot-devtools | 4.0.5 | GHSA-56v8-86gj-66jp |
| org.springframework.boot:spring-boot-security | 4.0.5 | GHSA-qrf8-rpgm-gx6r |
| org.springframework.boot:spring-boot-starter-mail | 4.0.5 | GHSA-9wxp-w4px-32vh |
| org.springframework.data:spring-data-commons | 4.0.4 | GHSA-5m4m-73w9-8433, GHSA-5vpf-xvv7-c8vh, GHSA-88fw-v6x4-3f58, GHSA-9fw2-h3hf-293r |
| org.springframework.data:spring-data-keyvalue | 4.0.4 | GHSA-xg2j-3hj6-pc24 |
| org.springframework.security:spring-security-config | 7.0.4 | GHSA-4vrc-j85c-598c, GHSA-4wrg-8wpc-h923 |
| org.springframework.security:spring-security-core | 7.0.4 | GHSA-vj7f-9q44-g5xv, GHSA-vxf7-qj7q-83fh, GHSA-x2wq-9x2f-fhj7 |
| org.springframework.security:spring-security-crypto | 7.0.4 | GHSA-vj7f-9q44-g5xv |
| org.springframework.security:spring-security-oauth2-jose | 7.0.4 | GHSA-cvc6-q2cp-2xhw |
| org.springframework.security:spring-security-web | 7.0.4 | GHSA-2jrg-rf5x-568g, GHSA-jvvm-h938-83p5, GHSA-vj7f-9q44-g5xv, GHSA-x2r2-rvhq-2mqv |
| org.springframework:spring-beans | 7.0.6 | GHSA-96vf-qc2m-7q49 |
| org.springframework:spring-core | 7.0.6 | GHSA-659m-px2c-25wj |
| org.springframework:spring-expression | 7.0.6 | GHSA-9f52-rjqv-25qv, GHSA-r5w3-xv2f-j59q, GHSA-wxpp-56q6-5pcg |
| org.springframework:spring-web | 7.0.6 | GHSA-53cv-4frm-9p27, GHSA-549f-4rpc-3rw9, GHSA-7m2p-62gw-p8qq |
| org.springframework:spring-webmvc | 7.0.6 | GHSA-3chg-m5w7-qfv5, GHSA-6p4f-wcwh-5vvm, GHSA-72pg-x5f8-j25j, GHSA-957g-f97v-vppc, GHSA-cjpg-rgq5-fr37, GHSA-cqhh-73qg-8434, GHSA-h3qp-gqrc-q736, GHSA-j9f9-w8pj-32f8, GHSA-mq64-j8f9-9gcj, GHSA-pc63-qcmh-9cmg, GHSA-wg35-8jpf-2xv3, GHSA-x23c-287f-qqv5 |
| org.thymeleaf:thymeleaf | 3.1.3.RELEASE | GHSA-c9ph-gxww-7744, GHSA-r4v4-5mwr-2fwr, GHSA-xjw8-8c5c-9r79 |
| org.thymeleaf:thymeleaf-spring6 | 3.1.3.RELEASE | GHSA-c9ph-gxww-7744, GHSA-r4v4-5mwr-2fwr, GHSA-xjw8-8c5c-9r79 |
| postcss | 8.4.31 | GHSA-6g55-p6wh-862q, GHSA-fxqj-rqcc-2cmp, GHSA-qx2v-qp2m-jg93, GHSA-r28c-9q8g-f849 |
| semver | 6.3.1, 7.8.0 | GHSA-rfgr-cjwv-66j6 |
| sharp | 0.34.5 | GHSA-f88m-g3jw-g9cj, GHSA-rgj7-g3m4-5g8c, GHSA-wq5f-xc86-pv6w |
| tools.jackson.core:jackson-core | 3.1.0 | GHSA-2m67-wjpj-xhg9, GHSA-7hhh-6rmp-j9qf, GHSA-p6pp-m3f8-5c89, GHSA-r7wm-3cxj-wff9 |
| tools.jackson.core:jackson-databind | 3.1.0 | GHSA-3pjw-73gf-8qr5, GHSA-5gvw-p9qm-jgwh, GHSA-5hh8-q8hv-fr38, GHSA-5jmj-h7xm-6q6v, GHSA-9fxm-vc8v-hj55, GHSA-cxp5-3px4-pw24, GHSA-gx83-3vf8-gh7j, GHSA-hgj6-7826-r7m5, GHSA-j3rv-43j4-c7qm, GHSA-q4xh-88c3-wmh7, GHSA-rcqc-6cw3-h962, GHSA-rmj7-2vxq-3g9f, GHSA-vvgp-rfg2-7rr6, GHSA-wjgm-6hv5-3cvf, GHSA-wv8q-qhhj-9h54 |
| zod | 3.25.76 | GHSA-mrhx-c7xc-m3w5 |
