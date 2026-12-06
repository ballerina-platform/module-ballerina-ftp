# Change Log
This file contains all the notable changes done to the Ballerina FTP package through the releases.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## Unreleased

### Changed

- [[#2804] Shorten the module summary so it is not truncated in the WSO2 Integrator connector view](https://github.com/wso2/product-integrator/issues/2804)

### Fixed

- [Read the FTP reply code from the server reply, not from an IP address or port in the error message](https://github.com/ballerina-platform/ballerina-library/issues/9383)
- [Count a socket read timeout as a connection failure in the circuit breaker](https://github.com/ballerina-platform/ballerina-library/issues/9430)
- [Retry only connection failures and transient server errors](https://github.com/ballerina-platform/ballerina-library/issues/9465)
- [Report a deleted file once, however many polls listed it](https://github.com/ballerina-platform/ballerina-library/issues/9288)
- [Report deletions when the watched directory becomes empty](https://github.com/ballerina-platform/ballerina-library/issues/9380)

## [2.22.0] - 2026-10-08

### Changed
- Upgrade to Swan Lake Update 14 and Java 25 with the stable release of `data.csv`

### Changed
- Update the Java platform to 25

## [2.21.0] - 2026-09-16

### Added
- [Apply the standard observability support for the FTP Library](https://github.com/ballerina-platform/module-ballerina-ftp/pull/1588)

### Fixed
- Fix the trigger metadata icons failing to render by removing the license header placed before the XML declaration

## [2.20.3] - 2026-09-08

- [[#9132] Updated Keywords and Reformat README for Connector Store Discoverability](https://github.com/ballerina-platform/ballerina-library/issues/9132)
- Add metadata jsons

## [2.20.2]

### Fixed

- [SFTP connection fails with servers requiring modern RSA algorithms](https://github.com/ballerina-platform/ballerina-library/issues/9032)
- [Support OpenSSH private key formats](https://github.com/ballerina-platform/ballerina-library/issues/8742)

## [2.20.1] 

### Fixed

- [Honor the configured SFTP `proxy.type` (`SOCKS5`/`STREAM`) instead of always using an HTTP proxy](https://github.com/ballerina-platform/ballerina-library/issues/8831)

## [2.20.0] - 2026-05-25

### Added

- [Add observability support for the FTP client and listener](https://github.com/ballerina-platform/ballerina-library/issues/8790)

## [2.19.0] - 2026-04-27

### Added

- Added `verifyHostName` field (default `true`) to `ftp:SecureSocket` to verify FTPS server certificate CN/SAN against the connect host.
- [Extend `ftp:SecureSocket.cert` to accept a PEM file path string in addition to `crypto:TrustStore` (parity with `http:SecureSocket`)](https://github.com/wso2/product-integrator/issues/830)

### Fixed

- [Apply the content method's `afterError` action when content binding fails before the handler is invoked and no `onError` method is declared](https://github.com/wso2/product-integrator/issues/1161)
- [Validate `fileAgeFilter` values at listener startup; reject negative `minAge`/`maxAge` and `minAge` greater than `maxAge`](https://github.com/wso2/product-integrator/issues/1151)
- [Enforce hostname verification and JDK cacerts trust chain for FTPS connections by default](https://github.com/wso2/product-integrator/issues/829)
- [Improve error messages for SFTP private-key load failures — surface the configured path and a useful hint instead of the Java object identity](https://github.com/ballerina-platform/ballerina-library/issues/8760)
- [Suppress JSch auto-discovery of default SSH identity files when no privateKey is configured](https://github.com/ballerina-platform/ballerina-library/issues/6769)
- [Reject empty-string `path` in `privateKey` / `secureSocket.key` / `secureSocket.cert` at client init, matching the listener-side behaviour](https://github.com/ballerina-platform/ballerina-library/issues/8762)
- [Disambiguate SFTP key-load failures (wrong/missing passphrase, malformed key) from generic connect failures](https://github.com/ballerina-platform/ballerina-library/issues/8763)
- [Wrap cryptic JVM keystore errors: detect PEM-as-keystore and guard against the literal "null" that appeared when the underlying exception had no message](https://github.com/wso2/product-integrator/issues/831)
- [Clarify the FTP listener "path is not a folder" error: name the FTP listener (instead of the unrelated "File system server connector") and include the configured remote path](https://github.com/wso2/product-integrator/issues/1139)

### Changed

- Restructure the Ballerina test suite into per-protocol and per-feature test projects under `ballerina-tests/`, with an isolated advisory-mode project for timing-sensitive (file-age/file-dependency) tests

## [2.18.1] - 2026-03-26

- [Fix conflicting JAR files with FTP and RT warning](https://github.com/ballerina-platform/ballerina-lang/issues/44463)

## [2.18.0] - 2026-03-12

### Added

- [Add automatic retry support with exponential backoff for FTP listener](https://github.com/ballerina-platform/ballerina-library/issues/8585)
- Updated minimum distribution version to 2201.13.2

### Fixed

- [Fix SFTP listener blocking on shutdown due to exec channel probe on restricted servers](https://github.com/ballerina-platform/ballerina-library/issues/8708)

## [2.17.1] - 2026-02-26

### Changed

- Downgrade data.csv version from 0.10.0 to 0.8.2

## [2.17.0] - 2026-02-20

### Added

- [Add post processing action support](https://github.com/ballerina-platform/ballerina-library/issues/8604)
- [Add service level monitoring config](https://github.com/ballerina-platform/ballerina-library/issues/8606)
- [Introduce onError remote function](https://github.com/ballerina-platform/ballerina-library/issues/8605)
- [Add Circuit breaker support](https://github.com/ballerina-platform/ballerina-library/issues/8382)
- [Add automatic retry support with exponential backoff for FTP client](https://github.com/ballerina-platform/ballerina-library/issues/8585)
- [Add FTP Listener Coordination Support](https://github.com/ballerina-platform/ballerina-library/issues/8490)
- [Add distinct error types](https://github.com/ballerina-platform/ballerina-library/issues/8597)
- [Incorporate the csv fail safe support in the FTP listener](https://github.com/ballerina-platform/ballerina-library/issues/8502)

### Changed

- Improve API documentation for public types, records, and client/listener methods

### Fixed

- [Fix FTP/SFTP listener not triggering when fileNamePattern is not specified](https://github.com/wso2/product-ballerina-integrator/issues/656)
- [Fix Listener silently fails when errors occur](https://github.com/ballerina-platform/ballerina-library/issues/8655)

## [2.16.0] - 2025-12-19

### Added

- [Add close API for the FTP clients](https://github.com/ballerina-platform/module-ballerina-ftp/pull/1519)
- [Added FTPS with SSL/TLS configuration](https://github.com/ballerina-platform/module-ballerina-ftp/pull/1523)
- [Added support for advanced file selection and processing](https://github.com/ballerina-platform/ballerina-library/issues/8376)
- [Improving Ballerina FTP Client with Copy, Move and IsExist API](https://github.com/ballerina-platform/ballerina-library/issues/8438)
- [Review Library/Connector API docs in BI editor](https://github.com/ballerina-platform/ballerina-library/issues/7736)
- [Added missing Commons VFS configuration parameters](https://github.com/ballerina-platform/ballerina-library/issues/8369)
- Add functionality for streaming put methods in ftp:Client
- Add functionality for type based put and get in ftp:Caller
- Deprecate `onFileDeleted` method and introduced `onFileDelete`

### Fixed

- [SFTP listener fails with insufficient error message](https://github.com/wso2/product-ballerina-integrator/issues/641)

## [2.15.1] - 2025-11-05

### Fixed

- Fix format specific functions in listener compiler validation failure

## [2.15.0] - 2025-11-03

### Added

- [Add databinding support for ftp:Client](https://github.com/ballerina-platform/ballerina-library/issues/6529)
- [Add a file content listener to read the content of a file once it is added to the remote file system](https://github.com/ballerina-platform/ballerina-library/issues/1490)

### Fixed

- [Fix SFTP authentication scenarios](https://github.com/ballerina-platform/ballerina-library/issues/8155)

## [2.14.1] - 2025-09-24

### Fixed

- [Fix the issue where the FTP URL is improperly formatted for the jail-break scnenarios](https://github.com/ballerina-platform/ballerina-library/issues/8267)
- Fix exposed passwords in logs
- Update dependency fix CVE-2025-48924 vulnerability

## [2.14.0] - 2025-08-21

### Added

- [Added support for `userDirIsRoot` configuration in FTP/SFTP clients and listeners to handle jailed home directory environments](https://github.com/ballerina-platform/ballerina-library/issues/8153)

### Fixed
- [Fix the issue where the FTP listener stops working if the file name is the same](https://github.com/ballerina-platform/ballerina-library/issues/8035)

## [2.13.1] - 2025-04-23

### Fixed

- [Address `CVE-2025-27553` vulnerability in Apache Commons VFS](https://github.com/ballerina-platform/ballerina-library/issues/7740)

## [2.12.0] - 2025-02-11

### Changed

- [Change the listener configuration as an included parameter](https://github.com/ballerina-platform/ballerina-library/issues/7494)

## [2.11.0] - 2024-08-20

### Fixed

- [Isolated the `ftp:Listener`](https://github.com/ballerina-platform/module-ballerina-ftp/pull/1287)

## [2.10.1] - 2024-07-24

## Added

- [Added customizable authentication methods in SFTP listener](https://github.com/ballerina-platform/ballerina-library/issues/6771)

## [2.10.0] - 2024-07-23

### Added

- [Added customizable authentication methods in SFTP client](https://github.com/ballerina-platform/ballerina-library/issues/6768)

## [2.9.1] - 2024-02-19

### Added

- [Added cause details to the errors](https://github.com/ballerina-platform/ballerina-library/issues/6064)

### Fixed

- [Fix NPE when reusing a file stream returned from a `ftp:get` operation](https://github.com/ballerina-platform/ballerina-library/issues/5990)

## [2.9.0] - 2023-09-15

### Changed

- [Changed disallowing service level annotations in the compiler plugin](https://github.com/ballerina-platform/ballerina-standard-library/issues/4741)
- [Make some of the Java classes proper utility classes](https://github.com/ballerina-platform/ballerina-standard-library/issues/5070)

## [2.7.1] - 2023-06-01

- [Fixed log manager getting reset by `ftp` module](https://github.com/ballerina-platform/ballerina-standard-library/issues/4478)

## [2.7.0] - 2023-04-10

### Changed
- [Exit the service when a panic occurs inside the service method](https://github.com/ballerina-platform/ballerina-standard-library/issues/4241)

## [2.5.1] - 2022-12-22

### Fixed

- [GraalVM build failure due to missing configs](https://github.com/ballerina-platform/ballerina-standard-library/issues/4483)

## [2.5.0] - 2022-11-29

### Changed
- [API docs updated](https://github.com/ballerina-platform/ballerina-standard-library/issues/3463)
- [Stopped Java client logs from appearing in the console](https://github.com/ballerina-platform/module-ballerina-ftp/pull/824)

## [2.4.1] - 2022-12-08

### Changed
- [Updated `commons-net` version to `3.9.0`](https://github.com/ballerina-platform/ballerina-standard-library/issues/3841)

## [2.3.0] - 2022-05-30

### Added
- [[#2525] Introduced `ftp:Caller` API and added as an optional parameter in `onFileChange` method](https://github.com/ballerina-platform/ballerina-standard-library/issues/2525)
- [[#1514] Added compiler plugin validation support for `ftp:Service`](https://github.com/ballerina-platform/ballerina-standard-library/issues/1514)
- [[#2704] Added code snippet generation for `ftp:Service`](https://github.com/ballerina-platform/ballerina-standard-library/issues/2704)

## [2.2.0] - 2022-01-28

### Changed
 - [[#2741] Remove `readonly` type of `ftp:WatchEvent` and support both `ftp:WatchEvent & readonly` and `ftp:WatchEvent` in `onFileChange` method](https://github.com/ballerina-platform/ballerina-standard-library/issues/2741)
 - [[#2549] Make `path` field to root and `fileNamePattern` field optional in `ftp:ListenerConfiguration`](https://github.com/ballerina-platform/ballerina-standard-library/issues/2549)

## [2.0.1] - 2021-11-20

### Changed
 - [[#2398] Mark Service type as distinct](https://github.com/ballerina-platform/ballerina-standard-library/issues/2398)

### Fixed
 - [[#2245] Remove warnings in both build and runtime](https://github.com/ballerina-platform/ballerina-standard-library/issues/2245)

## [2.0.0] - 2021-10-10

### Added
 - [[#1438] Add SFTP and related security](https://github.com/ballerina-platform/ballerina-standard-library/issues/1438)
 - [[#1607] Add the support for anonymous user](https://github.com/ballerina-platform/ballerina-standard-library/issues/1607)

### Changed
 - [[#1345] Introduce byte stream related functionality to FTP module](https://github.com/ballerina-platform/ballerina-standard-library/issues/1345)
 - [[#1388] Add verification for tests](https://github.com/ballerina-platform/ballerina-standard-library/issues/1388)
 - [[#1606] Rename `BasicAuth` record to `Credentials`](https://github.com/ballerina-platform/ballerina-standard-library/issues/1606)
 - [[#1506] Migrate required content of `wso2/transport-file` repository into the module](https://github.com/ballerina-platform/ballerina-standard-library/issues/1506)
 - [[#1648] Migrate the dependency library `org.wso2.org.apache.commons:commons-vfs2` to the latest version of the `org.apache.commons:commons-vfs2` library](https://github.com/ballerina-platform/ballerina-standard-library/issues/1648)
 - [[#1749] Initialize `VfsClientConnector` once when the FTP Client is initialized](https://github.com/ballerina-platform/ballerina-standard-library/issues/1749)
 - [[#1782] Throw an error when file/directory does not exist in the `isDirectory` method](https://github.com/ballerina-platform/ballerina-standard-library/issues/1782)
 - [[#1703] Revamp the logic of the FTP Listener](https://github.com/ballerina-platform/ballerina-standard-library/issues/1703)
 - [[#1940] Remove `arraySize` parameter from the `get` method of the FTP Client API](https://github.com/ballerina-platform/ballerina-standard-library/issues/1940)
 - [[#1957] Change `boolean` typed `compressInput` parameter of the `put` method of FTP Client to an `enum` type with the name, `compressionType`](https://github.com/ballerina-platform/ballerina-standard-library/issues/1957)
 - [[#1955] Make the access to the `WatchEvent` as `readonly` in the FTP Listener](https://github.com/ballerina-platform/ballerina-standard-library/issues/1955)

### Fixed
 - [[#1518] Remove thrown exceptions and make then return](https://github.com/ballerina-platform/ballerina-standard-library/issues/1518)
 - [[#1588] Add missing SFTP related configuration to Module.md](https://github.com/ballerina-platform/ballerina-standard-library/issues/1588)
 - [[#1523] Fix the issue of created zip file being corrupted](https://github.com/ballerina-platform/ballerina-standard-library/issues/1523)
 - [[#1546] Correctly handle errors of `get` method](https://github.com/ballerina-platform/ballerina-standard-library/issues/1546)
 - [[#108] Implement the `stop` functionality to the FTP connector](https://github.com/ballerina-platform/ballerina-standard-library/issues/108)
 - [[#106] Correctly set the `lastModifiedTime` and `fileSize` to the `FileInfo` object](https://github.com/ballerina-platform/ballerina-standard-library/issues/106)
