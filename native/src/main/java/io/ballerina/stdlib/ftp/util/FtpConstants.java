/*
 * Copyright (c) 2018 WSO2 Inc. (http://www.wso2.org) All Rights Reserved.
 *
 * WSO2 Inc. licenses this file to you under the Apache License,
 * Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package io.ballerina.stdlib.ftp.util;

import io.ballerina.runtime.api.utils.StringUtils;
import io.ballerina.runtime.api.values.BString;

/**
 * Constants for FTP operations.
 */
public class FtpConstants {

    private FtpConstants() {
        // private constructor
    }

    public static final String SUCCESSFULLY_FINISHED_THE_ACTION = "Successfully finished the action.";

    public static final String FILE_NAME_PATTERN = "fileNamePattern";
    public static final String SCHEME_SFTP = "sftp";
    public static final String SCHEME_FTP = "ftp";
    public static final String SCHEME_FTPS = "ftps";
    public static final String URI = "uri";
    public static final String PASSIVE_MODE = "PASSIVE_MODE";
    public static final String USER_DIR_IS_ROOT = "USER_DIR_IS_ROOT";
    public static final BString USER_DIR_IS_ROOT_FIELD = StringUtils.fromString("userDirIsRoot");
    public static final String DESTINATION = "destination";
    public static final String IDENTITY = "IDENTITY";
    public static final String IDENTITY_PASS_PHRASE = "IDENTITY_PASS_PHRASE";
    public static final String AVOID_PERMISSION_CHECK = "AVOID_PERMISSION_CHECK";
    public static final String PROPERTY_MAP = "map";
    public static final String VFS_CLIENT_CONNECTOR = "VfsClientConnector";
    public static final String FTP_ORG_NAME = "ballerina";
    public static final String FTP_MODULE_NAME = "ftp";
    public static final String ENTITY_BYTE_STREAM = "entity_byte_stream";
    public static final String READ_INPUT_STREAM = "readInputStream";
    public static final int ARRAY_SIZE = 8192;
    public static final String BYTE_STREAM_NEXT_FUNC = "next";
    public static final String BYTE_STREAM_CLOSE_FUNC = "close";
    public static final String STREAM_ENTRY_RECORD = "StreamEntry";
    public static final BString FIELD_VALUE = StringUtils.fromString("value");
    public static final String FTP_CALLER = "Caller";
    public static final String FTP_CLIENT = "Client";
    public static final String FTP_ERROR = "Error";

    public static final String FTP_SERVER_EVENT = "WatchEvent";
    public static final String FTP_WATCHEVENT_ADDED_FILES = "addedFiles";
    public static final String FTP_WATCHEVENT_DELETED_FILES = "deletedFiles";
    public static final String FTP_FILE_INFO = "FileInfo";
    public static final String FTP_SERVER_CONNECTOR = "serverConnector";
    public static final String FTP_ANONYMOUS_USERNAME = "anonymous";
    public static final String FTP_ANONYMOUS_PASSWORD = "";
    public static final String FTP_SERVICE_ENDPOINT_CONFIG = "serviceEndpointConfig";

    public static final String ENDPOINT_CONFIG_PROTOCOL = "protocol";
    public static final String ENDPOINT_CONFIG_HOST = "host";
    public static final String ENDPOINT_CONFIG_PORT = "port";
    public static final String ENDPOINT_CONFIG_USERNAME = "username";
    public static final String ENDPOINT_CONFIG_PASS_KEY = "password";
    public static final String ENDPOINT_CONFIG_PATH = "path";
    public static final String ENDPOINT_CONFIG_KEY_PATH = "path";
    public static final String ENDPOINT_CONFIG_FILE_PATTERN = "fileNamePattern";
    public static final String ENDPOINT_CONFIG_AUTH = "auth";
    public static final String ENDPOINT_CONFIG_CREDENTIALS = "credentials";
    public static final String ENDPOINT_CONFIG_PRIVATE_KEY = "privateKey";
    public static final String ENDPOINT_CONFIG_SECURE_SOCKET = "secureSocket";
    public static final String ENDPOINT_CONFIG_FTPS_MODE = "mode";
    public static final String ENDPOINT_CONFIG_KEYSTORE_PATH = "keystorePath";
    public static final String ENDPOINT_CONFIG_KEYSTORE_PASSWORD = "keystorePassword";
    public static final String ENDPOINT_CONFIG_TRUSTSTORE_PATH = "truststorePath";
    public static final String ENDPOINT_CONFIG_TRUSTSTORE_PASSWORD = "truststorePassword";
    public static final String ENDPOINT_CONFIG_VERIFY_HOST_NAME = "verifyHostName";
    public static final String ENDPOINT_CONFIG_TRUSTSTORE_IS_PEM = "truststoreIsPem";

    // Keys for extracting data from Ballerina Records
    public static final String SECURE_SOCKET_KEY = "key";
    public static final String SECURE_SOCKET_TRUSTSTORE = "cert";
    public static final String KEYSTORE_PATH_KEY = "path";
    public static final String KEYSTORE_PASSWORD_KEY = "password";

    // PEM truststore loading
    public static final String X509_CERTIFICATE_TYPE = "X.509";
    public static final String PEM_CERT_ALIAS_PREFIX = "ftp-pem-";

    public static final String ENDPOINT_CONFIG_PREFERRED_METHODS = "preferredMethods";
    public static final String ENDPOINT_CONFIG_LAX_DATABINDING = "laxDataBinding";
    
    // FTPS mode constants
    public static final String FTPS_MODE_IMPLICIT = "IMPLICIT";
    public static final String FTPS_MODE_EXPLICIT = "EXPLICIT";
    
    // FTPS data channel protection constants
    public static final String ENDPOINT_CONFIG_FTPS_DATA_CHANNEL_PROTECTION = "dataChannelProtection";
    public static final String FTPS_DATA_CHANNEL_PROTECTION_CLEAR = "CLEAR";
    public static final String FTPS_DATA_CHANNEL_PROTECTION_PRIVATE = "PRIVATE";
    public static final String FTPS_DATA_CHANNEL_PROTECTION_SAFE = "SAFE";
    public static final String FTPS_DATA_CHANNEL_PROTECTION_CONFIDENTIAL = "CONFIDENTIAL";
    public static final String ENDPOINT_CONFIG_CSV_FAIL_SAFE = "csvFailSafe";

    // Advanced file selection configuration constants
    public static final String ENDPOINT_CONFIG_FILE_AGE_FILTER = "fileAgeFilter";
    public static final String ENDPOINT_CONFIG_FILE_DEPENDENCY_CONDITIONS = "fileDependencyConditions";

    // File age filter fields
    public static final String FILE_AGE_FILTER_MIN_AGE = "minAge";
    public static final String FILE_AGE_FILTER_MAX_AGE = "maxAge";
    public static final String FILE_AGE_FILTER_AGE_CALCULATION_MODE = "ageCalculationMode";
    public static final String AGE_CALCULATION_MODE_LAST_MODIFIED = "LAST_MODIFIED";
    public static final String AGE_CALCULATION_MODE_CREATION_TIME = "CREATION_TIME";

    // File dependency condition fields
    public static final String DEPENDENCY_TARGET_PATTERN = "targetPattern";
    public static final String DEPENDENCY_REQUIRED_FILES = "requiredFiles";
    public static final String DEPENDENCY_MATCHING_MODE = "matchingMode";
    public static final String DEPENDENCY_REQUIRED_FILE_COUNT = "requiredFileCount";
    public static final String DEPENDENCY_MATCHING_MODE_ALL = "ALL";
    public static final String DEPENDENCY_MATCHING_MODE_ANY = "ANY";
    public static final String DEPENDENCY_MATCHING_MODE_EXACT_COUNT = "EXACT_COUNT";

    // Cron scheduling
    public static final String CRON_EXPRESSION = "cronExpression";

    // New VFS configuration constants
    public static final String CONNECT_TIMEOUT = "connectTimeout";
    public static final String SOCKET_CONFIG = "socketConfig";
    public static final String FTP_DATA_TIMEOUT = "ftpDataTimeout";
    public static final String FTP_SOCKET_TIMEOUT = "ftpSocketTimeout";
    public static final String SFTP_SESSION_TIMEOUT = "sftpSessionTimeout";
    public static final double DEFAULT_FTP_DATA_TIMEOUT = 120.0;
    public static final double DEFAULT_FTP_SOCKET_TIMEOUT = 60.0;
    public static final double DEFAULT_SFTP_SESSION_TIMEOUT = 300.0;
    public static final String FILE_TRANSFER_MODE = "fileTransferMode";
    public static final String SFTP_COMPRESSION = "sftpCompression";
    public static final String SFTP_KNOWN_HOSTS = "sftpSshKnownHosts";
    public static final String PROXY = "proxy";
    public static final String PROXY_HOST = "host";
    public static final String PROXY_PORT = "port";
    public static final String PROXY_TYPE = "type";
    public static final String PROXY_AUTH = "auth";
    public static final String PROXY_USERNAME = "username";
    public static final String PROXY_PASSWORD = "password";
    public static final String PROXY_COMMAND = "command";

    // FTP file type values
    public static final String FILE_TYPE_BINARY = "BINARY";
    public static final String FILE_TYPE_ASCII = "ASCII";

    // Proxy type values
    public static final String PROXY_TYPE_HTTP = "HTTP";
    public static final String PROXY_TYPE_SOCKS5 = "SOCKS5";
    public static final String PROXY_TYPE_STREAM = "STREAM";

    public static final String INPUT_CONTENT_FILE_PATH_KEY = "filePath";
    public static final String INPUT_CONTENT_IS_FILE_KEY = "isFile";
    public static final String INPUT_CONTENT_FILE_CONTENT_KEY = "fileContent";
    public static final String INPUT_CONTENT_TEXT_CONTENT_KEY = "textContent";
    public static final String INPUT_CONTENT_COMPRESS_INPUT_KEY = "compressInput";

    public static final String ON_FILE_CHANGE_REMOTE_FUNCTION = "onFileChange";

    // Content listener remote function names
    public static final String ON_FILE_REMOTE_FUNCTION = "onFile";
    public static final String ON_FILE_TEXT_REMOTE_FUNCTION = "onFileText";
    public static final String ON_FILE_JSON_REMOTE_FUNCTION = "onFileJson";
    public static final String ON_FILE_XML_REMOTE_FUNCTION = "onFileXml";
    public static final String ON_FILE_CSV_REMOTE_FUNCTION = "onFileCsv";
    public static final String ON_FILE_DELETE_REMOTE_FUNCTION = "onFileDelete";
    public static final String ON_FILE_DELETED_REMOTE_FUNCTION = "onFileDeleted";
    public static final String ON_ERROR_REMOTE_FUNCTION = "onError";

    // Error types
    public static final String CONTENT_BINDING_ERROR = "ContentBindingError";

    public static final String APACHE_VFS2_PACKAGE_NAME = "org.apache.commons.vfs2";
    public static final String BALLERINA_FTP_PACKAGE_NAME = "io.ballerina.stdlib.ftp";
    public static final String NO_AUTH_METHOD_ERROR = "No preferred auth method is specified in the " +
            "SFTP client configurations";

    // Native data keys used in client helper streams
    public static final String NATIVE_INPUT_STREAM = "Input_Stream";
    public static final String NATIVE_LAX_DATABINDING = "Lax_Data_Binding";
    public static final String NATIVE_STREAM_VALUE_TYPE = "Type";
    public static final String NATIVE_FILE_OBJECT = "File_Object";

    // Write options (string value of Ballerina enum)
    public static final String WRITE_OPTION_OVERWRITE = "OVERWRITE";
    public static final String WRITE_OPTION_APPEND = "APPEND";

    // Common error messages
    public static final String ERR_READING_STREAM = "Error occurred while reading stream";
    public static final String ERR_CREATE_STREAM = "Unable to create stream";

    // Retry configuration
    public static final String RETRY_CONFIG = "retryConfig";
    public static final String RETRY_COUNT = "count";
    public static final String RETRY_INTERVAL = "interval";
    public static final String RETRY_BACKOFF_FACTOR = "backOffFactor";
    public static final String RETRY_MAX_WAIT_INTERVAL = "maxWaitInterval";

    // Native data keys for retry
    public static final String NATIVE_RETRY_ENABLED = "Retry_Enabled";
    public static final String NATIVE_RETRY_COUNT = "Retry_Count";
    public static final String NATIVE_RETRY_INTERVAL = "Retry_Interval";
    public static final String NATIVE_RETRY_BACKOFF = "Retry_Backoff";
    public static final String NATIVE_RETRY_MAX_WAIT = "Retry_MaxWait";

    // Operation names for retry handler
    public static final String OP_GET_BYTES = "getBytes";
    public static final String OP_GET_TEXT = "getText";
    public static final String OP_GET_JSON = "getJson";
    public static final String OP_GET_XML = "getXml";
    public static final String OP_GET_CSV = "getCsv";

    // Circuit breaker configuration
    public static final String CIRCUIT_BREAKER = "circuitBreaker";
    public static final String CIRCUIT_BREAKER_NATIVE_DATA = "CircuitBreaker";
    public static final String CIRCUIT_BREAKER_OPEN_ERROR = "CircuitBreakerOpenError";

    // Service-level configuration annotation
    public static final String SERVICE_CONFIG_ANNOTATION = "ServiceConfig";
    public static final String SERVICE_CONFIG_PATH = "path";

    // Post-processing action annotation fields
    public static final String ANNOTATION_AFTER_PROCESS = "afterProcess";
    public static final String ANNOTATION_AFTER_ERROR = "afterError";
    public static final String ANNOTATION_MOVE_TO = "moveTo";
    public static final String ANNOTATION_PRESERVE_SUB_DIRS = "preserveSubDirs";
}
