/*
 * Copyright (c) 2019 WSO2 Inc. (http://www.wso2.org) All Rights Reserved.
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

package io.ballerina.stdlib.ftp.client;

import io.ballerina.runtime.api.Environment;
import io.ballerina.runtime.api.creators.ErrorCreator;
import io.ballerina.runtime.api.creators.TypeCreator;
import io.ballerina.runtime.api.types.PredefinedTypes;
import io.ballerina.runtime.api.types.TypeTags;
import io.ballerina.runtime.api.utils.StringUtils;
import io.ballerina.runtime.api.values.BArray;
import io.ballerina.runtime.api.values.BDecimal;
import io.ballerina.runtime.api.values.BError;
import io.ballerina.runtime.api.values.BMap;
import io.ballerina.runtime.api.values.BObject;
import io.ballerina.runtime.api.values.BStream;
import io.ballerina.runtime.api.values.BString;
import io.ballerina.runtime.api.values.BTypedesc;
import io.ballerina.runtime.api.values.BXml;
import io.ballerina.stdlib.ftp.client.circuitbreaker.CircuitBreaker;
import io.ballerina.stdlib.ftp.client.circuitbreaker.CircuitBreakerConfig;
import io.ballerina.stdlib.ftp.exception.BallerinaFtpException;
import io.ballerina.stdlib.ftp.exception.FtpInvalidConfigException;
import io.ballerina.stdlib.ftp.exception.RemoteFileSystemConnectorException;
import io.ballerina.stdlib.ftp.observability.FtpMetricsUtil;
import io.ballerina.stdlib.ftp.observability.FtpTracingUtil;
import io.ballerina.stdlib.ftp.transport.RemoteFileSystemConnectorFactory;
import io.ballerina.stdlib.ftp.transport.client.connector.contract.FtpAction;
import io.ballerina.stdlib.ftp.transport.client.connector.contract.VfsClientConnector;
import io.ballerina.stdlib.ftp.transport.client.connector.contractimpl.VfsClientConnectorImpl;
import io.ballerina.stdlib.ftp.transport.impl.RemoteFileSystemConnectorFactoryImpl;
import io.ballerina.stdlib.ftp.transport.message.RemoteFileSystemBaseMessage;
import io.ballerina.stdlib.ftp.transport.message.RemoteFileSystemMessage;
import io.ballerina.stdlib.ftp.util.BufferHolder;
import io.ballerina.stdlib.ftp.util.CSVUtils;
import io.ballerina.stdlib.ftp.util.FtpConstants;
import io.ballerina.stdlib.ftp.util.FtpUtil;
import io.ballerina.stdlib.io.utils.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import static io.ballerina.stdlib.ftp.util.FtpConstants.ENDPOINT_CONFIG_PREFERRED_METHODS;
import static io.ballerina.stdlib.ftp.util.FtpConstants.ENTITY_BYTE_STREAM;
import static io.ballerina.stdlib.ftp.util.FtpConstants.FTP_ERROR;
import static io.ballerina.stdlib.ftp.util.FtpConstants.READ_INPUT_STREAM;
import static io.ballerina.stdlib.ftp.util.FtpConstants.VFS_CLIENT_CONNECTOR;
import static io.ballerina.stdlib.ftp.util.FtpContentConverter.convertBytesToCsv;
import static io.ballerina.stdlib.ftp.util.FtpContentConverter.convertBytesToJson;
import static io.ballerina.stdlib.ftp.util.FtpContentConverter.convertBytesToString;
import static io.ballerina.stdlib.ftp.util.FtpContentConverter.convertBytesToXml;
import static io.ballerina.stdlib.ftp.util.FtpContentConverter.convertToBallerinaByteArray;
import static io.ballerina.stdlib.ftp.util.FtpContentConverter.deriveFileNamePrefix;
import static io.ballerina.stdlib.ftp.util.FtpUtil.ErrorType.Error;
import static io.ballerina.stdlib.ftp.util.FtpUtil.ErrorType.InvalidConfigError;
import static io.ballerina.stdlib.ftp.util.FtpUtil.extractCompressionConfiguration;
import static io.ballerina.stdlib.ftp.util.FtpUtil.extractFileTransferConfiguration;
import static io.ballerina.stdlib.ftp.util.FtpUtil.extractKnownHostsConfiguration;
import static io.ballerina.stdlib.ftp.util.FtpUtil.extractProxyConfiguration;
import static io.ballerina.stdlib.ftp.util.FtpUtil.extractTimeoutConfigurations;
import static io.ballerina.stdlib.ftp.util.FtpUtil.findRootCause;

/**
 * Contains functionality of FTP client.
 */
public class FtpClient {

    private static final Logger log = LoggerFactory.getLogger(FtpClient.class);
    private static final String CLIENT_CLOSED_ERROR_MESSAGE =
            "FTP Client is already closed, hence further operations are not allowed";

    private static final String ON_CLOSE_ERROR = "Error occurred while closing the FTP client: ";
    private static final String REMOTE_URL = "remoteUrl";

    private FtpClient() {
        // private constructor
    }

    /**
     * Gets the circuit breaker for a client, if configured.
     *
     * @param clientConnector The FTP client connector
     * @return The circuit breaker or null if not configured
     */
    private static CircuitBreaker getCircuitBreaker(BObject clientConnector) {
        return (CircuitBreaker) clientConnector.getNativeData(FtpConstants.CIRCUIT_BREAKER_NATIVE_DATA);
    }

    /**
     * Records that a request is starting. Call this BEFORE executing an operation.
     *
     * @param clientConnector The FTP client connector
     */
    private static void recordCircuitBreakerRequestStart(BObject clientConnector) {
        CircuitBreaker cb = getCircuitBreaker(clientConnector);
        if (cb != null) {
            cb.recordRequestStart();
        }
    }

    /**
     * Records the outcome of an operation. Call this AFTER the operation completes.
     *
     * @param clientConnector The FTP client connector
     * @param result The result from the operation
     * @return The result unchanged (circuit breaker state updated as side effect)
     */
    private static Object recordCircuitBreakerOutcome(BObject clientConnector, Object result) {
        CircuitBreaker cb = getCircuitBreaker(clientConnector);
        if (cb == null) {
            return result;
        }

        if (result instanceof BError bError) {
            // Pass the original cause to preserve exception type for categorization
            Throwable cause = bError.getCause();
            if (cause != null) {
                cb.recordOutcome(cause);
            } else {
                // Fallback to wrapping message if no cause available
                cb.recordOutcome(new RuntimeException(bError.getMessage()));
            }
        } else {
            cb.recordOutcome(null);
        }
        return result;
    }

    /**
     * Checks if circuit is open before starting an operation.
     * Returns the circuit breaker error if open, null otherwise.
     *
     * @param clientConnector The FTP client connector
     * @return BError if circuit is open, null if operation can proceed
     */
    private static BError getCircuitBreakerErrorIfOpen(BObject clientConnector) {
        CircuitBreaker cb = getCircuitBreaker(clientConnector);
        if (cb != null && cb.isOpen()) {
            return cb.createServiceUnavailableError();
        }
        return null;
    }

    private static Object sendTraces(Object result, Environment env, BObject clientConnector) {
        if (result instanceof BError bError) {
            String errorType = bError.getType() != null ? bError.getType().getName() : FtpMetricsUtil.UNKNOWN;
            FtpTracingUtil.sendErrorMetricsOnCurrentFrame(env, errorType);
        } else {
            FtpTracingUtil.sendSuccessMetricsOnCurrentFrame(env);
        }
        return result;
    }

    private static String getRemoteUrl(BObject clientConnector) {
        return (String) clientConnector.getNativeData(REMOTE_URL);
    }

    private static String getProtocol(BObject clientConnector) {
        return (String) clientConnector.getNativeData(FtpConstants.ENDPOINT_CONFIG_PROTOCOL);
    }

    public static Object initClientEndpoint(BObject clientEndpoint, BMap<Object, Object> config) {
        String protocol = extractProtocol(config);
        BError basicConfigError = configureClientEndpointBasic(clientEndpoint, config, protocol);
        if (basicConfigError != null) {
            return basicConfigError;
        }
        
        Map<String, Object> ftpConfig = new HashMap<>(20);
        Object authError = configureAuthentication(config, protocol, ftpConfig);
        if (authError != null) {
            return authError;
        }
        
        applyDefaultFtpConfig(config, ftpConfig);
        Object vfsError = extractVfsConfigurations(config, ftpConfig);
        if (vfsError != null) {
            return vfsError;
        }

        Object result = createAndStoreConnector(clientEndpoint, ftpConfig, config);
        if (!(result instanceof BError)) {
            FtpMetricsUtil.reportNewConnection(getRemoteUrl(clientEndpoint), getProtocol(clientEndpoint),
                    FtpMetricsUtil.CONTEXT_CLIENT);
        }
        return result;
    }

    private static String extractProtocol(BMap<Object, Object> config) {
        return (config.getStringValue(StringUtils.fromString(FtpConstants.ENDPOINT_CONFIG_PROTOCOL))).getValue();
    }

    private static BError configureClientEndpointBasic(BObject clientEndpoint, BMap<Object, Object> config,
                                                       String protocol) {
        clientEndpoint.addNativeData(FtpConstants.ENDPOINT_CONFIG_LAX_DATABINDING,
                config.getBooleanValue(StringUtils.fromString(FtpConstants.ENDPOINT_CONFIG_LAX_DATABINDING)));
        clientEndpoint.addNativeData(FtpConstants.ENDPOINT_CONFIG_CSV_FAIL_SAFE,
                config.getMapValue(StringUtils.fromString(FtpConstants.ENDPOINT_CONFIG_CSV_FAIL_SAFE)));

        // Store retry config if present
        BMap<?, ?> retryConfig = config.getMapValue(StringUtils.fromString(FtpConstants.RETRY_CONFIG));
        if (retryConfig == null) {
            clientEndpoint.addNativeData(FtpConstants.NATIVE_RETRY_ENABLED, false);
        } else {
            clientEndpoint.addNativeData(FtpConstants.NATIVE_RETRY_ENABLED, true);

            long count = retryConfig.getIntValue(StringUtils.fromString(FtpConstants.RETRY_COUNT));
            Object intervalObj = retryConfig.get(StringUtils.fromString(FtpConstants.RETRY_INTERVAL));
            double interval = ((BDecimal) intervalObj).floatValue();

            Object backOffFactorObj = retryConfig.get(StringUtils.fromString(FtpConstants.RETRY_BACKOFF_FACTOR));
            double backOffFactor = ((BDecimal) backOffFactorObj).floatValue();
            
            Object maxWaitIntervalObj = retryConfig.get(StringUtils.fromString(FtpConstants.RETRY_MAX_WAIT_INTERVAL));
            double maxWaitInterval = ((BDecimal) maxWaitIntervalObj).floatValue();

            BError retryValidationError = validateRetryConfig(count, interval, backOffFactor, maxWaitInterval);
            if (retryValidationError != null) {
                return retryValidationError;
            }

            clientEndpoint.addNativeData(FtpConstants.NATIVE_RETRY_COUNT, count);
            clientEndpoint.addNativeData(FtpConstants.NATIVE_RETRY_INTERVAL, interval);
            clientEndpoint.addNativeData(FtpConstants.NATIVE_RETRY_BACKOFF, backOffFactor);
            clientEndpoint.addNativeData(FtpConstants.NATIVE_RETRY_MAX_WAIT, maxWaitInterval);
        }

        Map<String, String> authMap = FtpUtil.getAuthMap(config, protocol);
        clientEndpoint.addNativeData(FtpConstants.ENDPOINT_CONFIG_USERNAME,
                authMap.get(FtpConstants.ENDPOINT_CONFIG_USERNAME));
        clientEndpoint.addNativeData(FtpConstants.ENDPOINT_CONFIG_PASS_KEY,
                authMap.get(FtpConstants.ENDPOINT_CONFIG_PASS_KEY));
        String host = (config.getStringValue(StringUtils.fromString(FtpConstants.ENDPOINT_CONFIG_HOST))).getValue();
        int port = FtpUtil.extractPortValue(config.getIntValue(StringUtils.fromString(
                FtpConstants.ENDPOINT_CONFIG_PORT)));
        clientEndpoint.addNativeData(FtpConstants.ENDPOINT_CONFIG_HOST, host);
        clientEndpoint.addNativeData(FtpConstants.ENDPOINT_CONFIG_PORT, port);
        clientEndpoint.addNativeData(FtpConstants.ENDPOINT_CONFIG_PROTOCOL, protocol);
        String hostPort = port > 0 ? host + ":" + port : host;
        clientEndpoint.addNativeData(REMOTE_URL, hostPort);
        return null;
    }

    private static BError validateRetryConfig(long count, double interval, double backOffFactor,
                                              double maxWaitInterval) {
        return FtpUtil.validateRetryConfig(count, interval, backOffFactor, maxWaitInterval);
    }

    private static Object configureAuthentication(BMap<Object, Object> config, String protocol, 
                                                   Map<String, Object> ftpConfig) {
        BMap auth = config.getMapValue(StringUtils.fromString(FtpConstants.ENDPOINT_CONFIG_AUTH));
        if (auth == null) {
            return null;
        }
        
        Object validationError = validateAuthProtocolCombination(auth, protocol);
        if (validationError != null) {
            return validationError;
        }
        
        Object pkError = configurePrivateKey(auth, ftpConfig);
        if (pkError != null) {
            return pkError;
        }

        if (auth.getMapValue(StringUtils.fromString(FtpConstants.ENDPOINT_CONFIG_SECURE_SOCKET)) != null
                && protocol.equals(FtpConstants.SCHEME_FTPS)) {
            Object ftpsError = configureFtpsSecureSocket(
                    auth.getMapValue(StringUtils.fromString(FtpConstants.ENDPOINT_CONFIG_SECURE_SOCKET)),
                    ftpConfig);
            if (ftpsError != null) {
                return ftpsError;
            }
        }
        
        if (protocol.equals(FtpConstants.SCHEME_SFTP)) {
            ftpConfig.put(ENDPOINT_CONFIG_PREFERRED_METHODS, 
                    FtpUtil.getPreferredMethodsFromAuthConfig(auth));
        }
        
        return null;
    }

    private static Object validateAuthProtocolCombination(BMap auth, String protocol) {
        final BMap privateKey = auth.getMapValue(StringUtils.fromString(
                FtpConstants.ENDPOINT_CONFIG_PRIVATE_KEY));
        final BMap secureSocket = auth.getMapValue(StringUtils.fromString(
                FtpConstants.ENDPOINT_CONFIG_SECURE_SOCKET));
        
        if (privateKey != null && !protocol.equals(FtpConstants.SCHEME_SFTP)) {
            return FtpUtil.createError("privateKey can only be used with SFTP protocol.", Error.errorType());
        }
        
        if (secureSocket != null && !protocol.equals(FtpConstants.SCHEME_FTPS)) {
            return FtpUtil.createError("secureSocket can only be used with FTPS protocol.", Error.errorType());
        }
        
        return null;
    }

    private static Object configurePrivateKey(BMap auth, Map<String, Object> ftpConfig) {
        final BMap privateKey = auth.getMapValue(StringUtils.fromString(
                FtpConstants.ENDPOINT_CONFIG_PRIVATE_KEY));

        if (privateKey == null) {
            return null;
        }

        final BString privateKeyPath = privateKey.getStringValue(StringUtils.fromString(
                FtpConstants.ENDPOINT_CONFIG_KEY_PATH));
        if (privateKeyPath == null || privateKeyPath.getValue().isBlank()) {
            return FtpUtil.createError("privateKey path cannot be empty.",
                    InvalidConfigError.errorType());
        }
        ftpConfig.put(FtpConstants.IDENTITY, privateKeyPath.getValue());

        final BString privateKeyPassword = privateKey.getStringValue(StringUtils.fromString(
                FtpConstants.ENDPOINT_CONFIG_PASS_KEY));
        if (privateKeyPassword != null && !privateKeyPassword.getValue().isEmpty()) {
            ftpConfig.put(FtpConstants.IDENTITY_PASS_PHRASE, privateKeyPassword.getValue());
        }
        return null;
    }

    private static void applyDefaultFtpConfig(BMap<Object, Object> config, Map<String, Object> ftpConfig) {
        ftpConfig.put(FtpConstants.PASSIVE_MODE, String.valueOf(true));
        boolean userDirIsRoot = config.getBooleanValue(FtpConstants.USER_DIR_IS_ROOT_FIELD);
        ftpConfig.put(FtpConstants.USER_DIR_IS_ROOT, String.valueOf(userDirIsRoot));
        ftpConfig.put(FtpConstants.AVOID_PERMISSION_CHECK, String.valueOf(true));
    }

    private static Object extractVfsConfigurations(BMap<Object, Object> config, Map<String, Object> ftpConfig) {
        try {
            extractTimeoutConfigurations(config, ftpConfig);
            extractFileTransferConfiguration(config, ftpConfig);
            extractCompressionConfiguration(config, ftpConfig);
            extractKnownHostsConfiguration(config, ftpConfig);
            extractProxyConfiguration(config, ftpConfig);
            return null;
        } catch (FtpInvalidConfigException e) {
            return FtpUtil.createError(e.getMessage(), InvalidConfigError.errorType());
        }
    }

    private static Object createAndStoreConnector(BObject clientEndpoint, Map<String, Object> ftpConfig,
                                                    BMap<Object, Object> config) {

        String url;
        try {
            url = FtpUtil.createUrl(clientEndpoint, "");
        } catch (BallerinaFtpException e) {
            return FtpUtil.createError(e.getMessage(), Error.errorType());
        }

        ftpConfig.put(FtpConstants.URI, url);
        clientEndpoint.addNativeData(FtpConstants.PROPERTY_MAP, ftpConfig);

        RemoteFileSystemConnectorFactory fileSystemConnectorFactory = new RemoteFileSystemConnectorFactoryImpl();
        try {
            VfsClientConnector connector = fileSystemConnectorFactory.createVfsClientConnector(ftpConfig);
            clientEndpoint.addNativeData(VFS_CLIENT_CONNECTOR, connector);

            // Initialize circuit breaker if configured
            Object circuitBreakerError = initializeCircuitBreaker(clientEndpoint, config);
            if (circuitBreakerError != null) {
                return circuitBreakerError;
            }

            return null;
        } catch (RemoteFileSystemConnectorException e) {
            String errorType = FtpUtil.getErrorTypeForException(e);
            return FtpUtil.createError(e.getMessage(), findRootCause(e), errorType);
        }
    }

    private static Object initializeCircuitBreaker(BObject clientEndpoint, BMap<Object, Object> config) {
        BMap<BString, Object> cbConfig = (BMap<BString, Object>) config.getMapValue(
                StringUtils.fromString(FtpConstants.CIRCUIT_BREAKER));
        if (cbConfig == null) {
            return null;
        }

        try {
            CircuitBreakerConfig circuitBreakerConfig = CircuitBreakerConfig.fromBMap(cbConfig);
            CircuitBreaker circuitBreaker = new CircuitBreaker(circuitBreakerConfig);
            clientEndpoint.addNativeData(FtpConstants.CIRCUIT_BREAKER_NATIVE_DATA, circuitBreaker);
            log.debug("Circuit breaker initialized for FTP client");
            return null;
        } catch (BallerinaFtpException e) {
            return FtpUtil.createError(e.getMessage(), Error.errorType());
        }
    }

    private static Object configureFtpsSecureSocket(BMap secureSocket, Map<String, Object> ftpConfig) {
        FtpUtil.configureFtpsMode(secureSocket, ftpConfig);
        FtpUtil.configureFtpsDataChannelProtection(secureSocket, ftpConfig);

        boolean verifyHostName = secureSocket.getBooleanValue(
                StringUtils.fromString(FtpConstants.ENDPOINT_CONFIG_VERIFY_HOST_NAME));
        ftpConfig.put(FtpConstants.ENDPOINT_CONFIG_VERIFY_HOST_NAME, verifyHostName);

        String keyStorePath = FtpUtil.extractAndConfigureStore(secureSocket, FtpConstants.SECURE_SOCKET_KEY,
                FtpConstants.ENDPOINT_CONFIG_KEYSTORE_PATH,
                FtpConstants.ENDPOINT_CONFIG_KEYSTORE_PASSWORD,
                ftpConfig);
        if (keyStorePath != null && keyStorePath.isBlank()) {
            return FtpUtil.createError("secureSocket.key.path cannot be empty.",
                    InvalidConfigError.errorType());
        }

        String trustStorePath = FtpUtil.extractAndConfigureStore(secureSocket, FtpConstants.SECURE_SOCKET_TRUSTSTORE,
                FtpConstants.ENDPOINT_CONFIG_TRUSTSTORE_PATH,
                FtpConstants.ENDPOINT_CONFIG_TRUSTSTORE_PASSWORD,
                ftpConfig);
        if (trustStorePath != null && trustStorePath.isBlank()) {
            return FtpUtil.createError("secureSocket.cert.path cannot be empty.",
                    InvalidConfigError.errorType());
        }

        return null;
    }

    /**
     * @deprecated : use typed getters like getBytes/getText/getJson/getXml/getCsv or their streaming variants.
     */
    @Deprecated
    public static Object getFirst(Environment env, BObject clientConnector, BString filePath) {
        VfsClientConnectorImpl connector = (VfsClientConnectorImpl) clientConnector.getNativeData(VFS_CLIENT_CONNECTOR);
        if (connector == null) {
            return FtpUtil.createError(CLIENT_CLOSED_ERROR_MESSAGE, FTP_ERROR);
        }
        clientConnector.addNativeData(ENTITY_BYTE_STREAM, null);
        return env.yieldAndRun(() -> {
            CompletableFuture<Object> balFuture = new CompletableFuture<>();
            FtpClientListener connectorListener = new FtpClientListener(balFuture, false,
                    remoteFileSystemBaseMessage -> FtpClientHelper.executeGetAction(remoteFileSystemBaseMessage,
                            balFuture, clientConnector));
            connector.addListener(connectorListener);
            connector.send(null, FtpAction.GET, filePath.getValue(), null);
            return getResult(balFuture);
        });
    }

    /**
     * @deprecated : use getBytesAsStream or getCsvAsStream instead of this legacy accessor.
     */
    @Deprecated
    public static Object get(BObject clientConnector) {
        return FtpClientHelper.generateInputStreamEntry((InputStream) clientConnector.getNativeData(READ_INPUT_STREAM));
    }

    public static Object getBytes(Environment env, BObject clientConnector, BString filePath) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_GET, filePath.getValue());
        Object result = FtpRetryHelper.executeWithRetry(
                clientConnector,
                () -> {
                    Object content = getAllContent(env, clientConnector, filePath);
                    if (content instanceof byte[]) {
                        byte[] bytes = (byte[]) content;
                        FtpMetricsUtil.reportBytesTransferred(getRemoteUrl(clientConnector),
                                getProtocol(clientConnector), FtpMetricsUtil.CONTEXT_CLIENT,
                                FtpMetricsUtil.OPERATION_TYPE_GET, bytes.length);
                        return convertToBallerinaByteArray(bytes);
                    }
                    return content;
                },
                FtpConstants.OP_GET_BYTES,
                filePath.getValue()
        );
        return sendTraces(result, env, clientConnector);
    }

    public static Object getText(Environment env, BObject clientConnector, BString filePath) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_GET, filePath.getValue());
        Object result = FtpRetryHelper.executeWithRetry(
                clientConnector,
                () -> {
                    Object content = getAllContent(env, clientConnector, filePath);
                    if (content instanceof byte[]) {
                        byte[] bytes = (byte[]) content;
                        FtpMetricsUtil.reportBytesTransferred(getRemoteUrl(clientConnector),
                                getProtocol(clientConnector), FtpMetricsUtil.CONTEXT_CLIENT,
                                FtpMetricsUtil.OPERATION_TYPE_GET, bytes.length);
                        return convertBytesToString(bytes);
                    }
                    return content;
                },
                FtpConstants.OP_GET_TEXT,
                filePath.getValue()
        );
        return sendTraces(result, env, clientConnector);
    }

    public static Object getJson(Environment env, BObject clientConnector, BString filePath, BTypedesc typeDesc) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_GET, filePath.getValue());
        boolean laxDataBinding = (boolean) clientConnector.getNativeData(FtpConstants.ENDPOINT_CONFIG_LAX_DATABINDING);
        Object result = FtpRetryHelper.executeWithRetry(
                clientConnector,
                () -> {
                    Object content = getAllContent(env, clientConnector, filePath);
                    if (content instanceof byte[]) {
                        byte[] bytes = (byte[]) content;
                        FtpMetricsUtil.reportBytesTransferred(getRemoteUrl(clientConnector),
                                getProtocol(clientConnector), FtpMetricsUtil.CONTEXT_CLIENT,
                                FtpMetricsUtil.OPERATION_TYPE_GET, bytes.length);
                        return convertBytesToJson(bytes, typeDesc.getDescribingType(), laxDataBinding,
                                filePath.getValue());
                    }
                    return content;
                },
                FtpConstants.OP_GET_JSON,
                filePath.getValue()
        );
        return sendTraces(result, env, clientConnector);
    }

    public static Object getXml(Environment env, BObject clientConnector, BString filePath, BTypedesc typeDesc) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_GET, filePath.getValue());
        boolean laxDataBinding = (boolean) clientConnector.getNativeData(FtpConstants.ENDPOINT_CONFIG_LAX_DATABINDING);
        Object result = FtpRetryHelper.executeWithRetry(
                clientConnector,
                () -> {
                    Object content = getAllContent(env, clientConnector, filePath);
                    if (content instanceof byte[]) {
                        byte[] bytes = (byte[]) content;
                        FtpMetricsUtil.reportBytesTransferred(getRemoteUrl(clientConnector),
                                getProtocol(clientConnector), FtpMetricsUtil.CONTEXT_CLIENT,
                                FtpMetricsUtil.OPERATION_TYPE_GET, bytes.length);
                        return convertBytesToXml(bytes, typeDesc.getDescribingType(), laxDataBinding,
                                filePath.getValue());
                    }
                    return content;
                },
                FtpConstants.OP_GET_XML,
                filePath.getValue()
        );
        return sendTraces(result, env, clientConnector);
    }

    public static Object getCsv(Environment env, BObject clientConnector, BString filePath, BTypedesc typeDesc) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_GET, filePath.getValue());
        boolean laxDataBinding = (boolean) clientConnector.getNativeData(FtpConstants.ENDPOINT_CONFIG_LAX_DATABINDING);
        BMap<?, ?> csvFailSafe = (BMap<?, ?>) clientConnector.getNativeData(FtpConstants.ENDPOINT_CONFIG_CSV_FAIL_SAFE);
        String fileNamePrefix = deriveFileNamePrefix(filePath);
        Object result = FtpRetryHelper.executeWithRetry(
                clientConnector,
                () -> {
                    Object content = getAllContent(env, clientConnector, filePath);
                    if (content instanceof byte[]) {
                        byte[] bytes = (byte[]) content;
                        FtpMetricsUtil.reportBytesTransferred(getRemoteUrl(clientConnector),
                                getProtocol(clientConnector), FtpMetricsUtil.CONTEXT_CLIENT,
                                FtpMetricsUtil.OPERATION_TYPE_GET, bytes.length);
                        return convertBytesToCsv(env, bytes, typeDesc.getDescribingType(),
                                laxDataBinding, csvFailSafe, fileNamePrefix, filePath.getValue());
                    }
                    return content;
                },
                FtpConstants.OP_GET_CSV,
                filePath.getValue()
        );
        return sendTraces(result, env, clientConnector);
    }

    public static Object getBytesAsStream(Environment env, BObject clientConnector, BString filePath) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_GET, filePath.getValue());
        VfsClientConnectorImpl connector = (VfsClientConnectorImpl) clientConnector.getNativeData(VFS_CLIENT_CONNECTOR);
        if (connector == null) {
            return sendTraces(FtpUtil.createError(CLIENT_CLOSED_ERROR_MESSAGE, FTP_ERROR),
                    env, clientConnector);
        }

        // Check circuit breaker before proceeding
        BError cbError = getCircuitBreakerErrorIfOpen(clientConnector);
        if (cbError != null) {
            return sendTraces(cbError, env, clientConnector);
        }

        boolean laxDataBinding = (boolean) clientConnector.getNativeData(FtpConstants.ENDPOINT_CONFIG_LAX_DATABINDING);
        Object result = env.yieldAndRun(() -> {
            recordCircuitBreakerRequestStart(clientConnector);
            CompletableFuture<Object> balFuture = new CompletableFuture<>();
            FtpClientListener connectorListener = new FtpClientListener(balFuture, false,
                    remoteFileSystemBaseMessage ->
                            FtpClientHelper.executeStreamingAction(remoteFileSystemBaseMessage,
                                    balFuture, TypeCreator.createArrayType(PredefinedTypes.TYPE_BYTE), laxDataBinding));
            connector.addListener(connectorListener);
            connector.send(null, FtpAction.GET, filePath.getValue(), null);
            return recordCircuitBreakerOutcome(clientConnector, getResult(balFuture));
        });
        return sendTraces(result, env, clientConnector);
    }

    public static Object getCsvAsStream(Environment env, BObject clientConnector, BString filePath,
                                        BTypedesc typeDesc) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_GET, filePath.getValue());
        VfsClientConnectorImpl connector = (VfsClientConnectorImpl) clientConnector.getNativeData(VFS_CLIENT_CONNECTOR);
        if (connector == null) {
            return sendTraces(FtpUtil.createError(CLIENT_CLOSED_ERROR_MESSAGE, FTP_ERROR),
                    env, clientConnector);
        }

        // Check circuit breaker before proceeding
        BError cbError = getCircuitBreakerErrorIfOpen(clientConnector);
        if (cbError != null) {
            return sendTraces(cbError, env, clientConnector);
        }

        boolean laxDataBinding = (boolean) clientConnector.getNativeData(FtpConstants.ENDPOINT_CONFIG_LAX_DATABINDING);
        Object result = env.yieldAndRun(() -> {
            recordCircuitBreakerRequestStart(clientConnector);
            CompletableFuture<Object> balFuture = new CompletableFuture<>();
            FtpClientListener connectorListener = new FtpClientListener(balFuture, false,
                    remoteFileSystemBaseMessage ->
                            FtpClientHelper.executeStreamingAction(remoteFileSystemBaseMessage,
                                    balFuture, typeDesc.getDescribingType(), laxDataBinding));
            connector.addListener(connectorListener);
            connector.send(null, FtpAction.GET, filePath.getValue(), null);
            return recordCircuitBreakerOutcome(clientConnector, getResult(balFuture));
        });
        return sendTraces(result, env, clientConnector);
    }

    private static Object getAllContent(Environment env, BObject clientConnector, BString filePath) {
        VfsClientConnectorImpl connector = (VfsClientConnectorImpl) clientConnector.getNativeData(VFS_CLIENT_CONNECTOR);
        if (connector == null) {
            return FtpUtil.createError(CLIENT_CLOSED_ERROR_MESSAGE, FTP_ERROR);
        }

        // Check circuit breaker before proceeding
        BError cbError = getCircuitBreakerErrorIfOpen(clientConnector);
        if (cbError != null) {
            return cbError;
        }

        return env.yieldAndRun(() -> {
            recordCircuitBreakerRequestStart(clientConnector);
            CompletableFuture<Object> balFuture = new CompletableFuture<>();
            FtpClientListener connectorListener = new FtpClientListener(balFuture, false,
                    remoteFileSystemBaseMessage -> FtpClientHelper.executeGetAllAction(remoteFileSystemBaseMessage,
                            balFuture));
            connector.addListener(connectorListener);
            connector.send(null, FtpAction.GET_ALL, filePath.getValue(), null);
            Object result = getResult(balFuture);
            return recordCircuitBreakerOutcome(clientConnector, result);
        });
    }

    public static Object closeInputByteStream(BObject clientObject) {
        InputStream readInputStream = (InputStream) clientObject.getNativeData(READ_INPUT_STREAM);
        if (readInputStream != null) {
            try {
                readInputStream.close();
                clientObject.addNativeData(READ_INPUT_STREAM, null);
                clientObject.addNativeData(ENTITY_BYTE_STREAM, null);
                return null;
            } catch (IOException e) {
                return IOUtils.createError(e);
            }
        } else {
            return null;
        }
    }

    public static Object close(BObject clientConnector) {
        String url = getRemoteUrl(clientConnector);
        String protocol = getProtocol(clientConnector);
        VfsClientConnectorImpl connector = (VfsClientConnectorImpl) clientConnector.getNativeData(VFS_CLIENT_CONNECTOR);
        if (connector == null) {
            return null;
        }
        Object error = null;
        try {
            connector.close();
        } catch (Exception exception) {
            error = FtpUtil.createError(ON_CLOSE_ERROR + exception.getMessage(), exception, FTP_ERROR);
        } finally {
            clientConnector.addNativeData(VFS_CLIENT_CONNECTOR, null);
            FtpMetricsUtil.reportConnectionClose(url, protocol, FtpMetricsUtil.CONTEXT_CLIENT);
        }
        return error;
    }

    /**
     * @deprecated : use putBytes/putText/putJson/putXml/putCsv or the streaming variants with APPEND option.
     */
    @Deprecated
    public static Object append(Environment env, BObject clientConnector, BMap<Object, Object> inputContent) {
        VfsClientConnectorImpl connector = (VfsClientConnectorImpl) clientConnector.getNativeData(VFS_CLIENT_CONNECTOR);
        if (connector == null) {
            return FtpUtil.createError(CLIENT_CLOSED_ERROR_MESSAGE, FTP_ERROR);
        }
        boolean isFile = inputContent.getBooleanValue(StringUtils.fromString(
                FtpConstants.INPUT_CONTENT_IS_FILE_KEY));
        RemoteFileSystemMessage message;
        if (isFile) {
            InputStream stream = FtpClientHelper.getUploadStream(env, clientConnector, inputContent, true);
            message = new RemoteFileSystemMessage(stream);
        } else {
            String textContent = (inputContent.getStringValue(StringUtils.fromString(
                    FtpConstants.INPUT_CONTENT_TEXT_CONTENT_KEY))).getValue();
            InputStream stream = new ByteArrayInputStream(textContent.getBytes());
            message = new RemoteFileSystemMessage(stream);
        }
        return env.yieldAndRun(() -> {
            CompletableFuture<Object> balFuture = new CompletableFuture<>();
            FtpClientListener connectorListener = new FtpClientListener(balFuture, true,
                    remoteFileSystemBaseMessage -> FtpClientHelper.executeGenericAction());
            connector.addListener(connectorListener);
            connector.send(message, FtpAction.APPEND, (inputContent.getStringValue(StringUtils.fromString(
                    FtpConstants.INPUT_CONTENT_FILE_PATH_KEY))).getValue(), null);
            return getResult(balFuture);
        });
    }

    /**
     * @deprecated : use typed put methods (putBytes/putText/putJson/putXml/putCsv) instead.
     */
    @Deprecated
    public static Object put(Environment env, BObject clientConnector, BMap<Object, Object> inputContent) {
        VfsClientConnectorImpl connector = (VfsClientConnectorImpl) clientConnector.getNativeData(VFS_CLIENT_CONNECTOR);
        if (connector == null) {
            return FtpUtil.createError(CLIENT_CLOSED_ERROR_MESSAGE, FTP_ERROR);
        }
        Map<String, String> propertyMap = new HashMap<>(
                (Map<String, String>) clientConnector.getNativeData(FtpConstants.PROPERTY_MAP));
        boolean isFile = inputContent.getBooleanValue(StringUtils.fromString(FtpConstants.INPUT_CONTENT_IS_FILE_KEY));
        boolean compressInput = inputContent.getBooleanValue(StringUtils.fromString(
                FtpConstants.INPUT_CONTENT_COMPRESS_INPUT_KEY));
        if (compressInput) {
            String targetPath = inputContent.getStringValue(StringUtils.fromString(
                    FtpConstants.INPUT_CONTENT_FILE_PATH_KEY)).getValue();
            if (targetPath.isEmpty() || targetPath.endsWith("/")) {
                return FtpUtil.createError("Cannot compress to '" + targetPath + "': the path does not name a file",
                        Error.errorType());
            }
        }
        InputStream stream = FtpClientHelper.getUploadStream(env, clientConnector, inputContent, isFile);
        RemoteFileSystemMessage message;
        ByteArrayInputStream compressedStream = null;

        if (stream != null) {
            if (compressInput) {
                compressedStream = FtpUtil.compress(stream, (inputContent.getStringValue(StringUtils.fromString(
                        FtpConstants.INPUT_CONTENT_FILE_PATH_KEY))).getValue());
                message = FtpClientHelper.getCompressedMessage(clientConnector, (inputContent.getStringValue(
                        StringUtils.fromString(FtpConstants.INPUT_CONTENT_FILE_PATH_KEY))).getValue(),
                        propertyMap, compressedStream);
            } else {
                try {
                    message = FtpClientHelper.getUncompressedMessage(clientConnector, (inputContent.getStringValue(
                            StringUtils.fromString(FtpConstants.INPUT_CONTENT_FILE_PATH_KEY))).getValue(),
                            propertyMap, stream);
                } catch (BallerinaFtpException e) {
                    return FtpUtil.createError(e.getMessage(), Error.errorType());
                }
            }
        } else {
            return FtpUtil.createError("Error while reading a file", Error.errorType());
        }
        Object result = env.yieldAndRun(() -> {
            CompletableFuture<Object> balFuture = new CompletableFuture<>();
            FtpClientListener connectorListener = new FtpClientListener(balFuture, true,
                    remoteFileSystemBaseMessage -> FtpClientHelper.executeGenericAction());
            connector.addListener(connectorListener);
            String filePath = (inputContent.getStringValue(
                    StringUtils.fromString(FtpConstants.INPUT_CONTENT_FILE_PATH_KEY))).getValue();
            if (compressInput) {
                filePath = FtpUtil.getCompressedFileName(filePath);
            }
            connector.send(message, FtpAction.PUT, filePath, null);
            return getResult(balFuture);
        });
        try {
            stream.close();
            if (compressedStream != null) {
                compressedStream.close();
            }
        } catch (IOException e) {
            log.error("Error in closing stream");
        }
        return result;
    }

    public static Object putBytes(Environment env, BObject clientConnector, BString path, BArray inputContent,
                                  BString options) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_PUT, path.getValue());
        byte[] bytes = inputContent.getBytes();
        InputStream stream = new ByteArrayInputStream(bytes);
        RemoteFileSystemMessage message = new RemoteFileSystemMessage(stream);
        Object result = putGenericAction(env, clientConnector, path, options, message);
        if (!(result instanceof BError)) {
            FtpMetricsUtil.reportBytesTransferred(getRemoteUrl(clientConnector),
                    getProtocol(clientConnector), FtpMetricsUtil.CONTEXT_CLIENT,
                    FtpMetricsUtil.OPERATION_TYPE_PUT, bytes.length);
        }
        return sendTraces(result, env, clientConnector);
    }

    public static Object putText(Environment env, BObject clientConnector, BString path, BString inputContent,
                                 BString options) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_PUT, path.getValue());
        byte[] bytes = inputContent.getValue().getBytes(StandardCharsets.UTF_8);
        InputStream stream = new ByteArrayInputStream(bytes);
        RemoteFileSystemMessage message = new RemoteFileSystemMessage(stream);
        Object result = putGenericAction(env, clientConnector, path, options, message);
        if (!(result instanceof BError)) {
            FtpMetricsUtil.reportBytesTransferred(getRemoteUrl(clientConnector),
                    getProtocol(clientConnector), FtpMetricsUtil.CONTEXT_CLIENT,
                    FtpMetricsUtil.OPERATION_TYPE_PUT, bytes.length);
        }
        return sendTraces(result, env, clientConnector);
    }

    public static Object putJson(Environment env, BObject clientConnector, BString path, BString inputContent,
                                 BString options) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_PUT, path.getValue());
        byte[] bytes = inputContent.getValue().getBytes(StandardCharsets.UTF_8);
        InputStream stream = new ByteArrayInputStream(bytes);
        RemoteFileSystemMessage message = new RemoteFileSystemMessage(stream);
        Object result = putGenericAction(env, clientConnector, path, options, message);
        if (!(result instanceof BError)) {
            FtpMetricsUtil.reportBytesTransferred(getRemoteUrl(clientConnector),
                    getProtocol(clientConnector), FtpMetricsUtil.CONTEXT_CLIENT,
                    FtpMetricsUtil.OPERATION_TYPE_PUT, bytes.length);
        }
        return sendTraces(result, env, clientConnector);
    }

    public static Object putXml(Environment env, BObject clientConnector, BString path, BXml inputContent,
                                BString options) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_PUT, path.getValue());
        byte[] bytes = inputContent.toString().getBytes(StandardCharsets.UTF_8);
        InputStream stream = new ByteArrayInputStream(bytes);
        RemoteFileSystemMessage message = new RemoteFileSystemMessage(stream);
        Object result = putGenericAction(env, clientConnector, path, options, message);
        if (!(result instanceof BError)) {
            FtpMetricsUtil.reportBytesTransferred(getRemoteUrl(clientConnector),
                    getProtocol(clientConnector), FtpMetricsUtil.CONTEXT_CLIENT,
                    FtpMetricsUtil.OPERATION_TYPE_PUT, bytes.length);
        }
        return sendTraces(result, env, clientConnector);
    }

    public static Object putCsv(Environment env, BObject clientConnector, BString path, BArray inputContent,
                                BString options) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_PUT, path.getValue());
        boolean addHeader = !options.getValue().equals(FtpConstants.WRITE_OPTION_APPEND);
        String convertToCsv = CSVUtils.convertToCsv(inputContent, addHeader);
        byte[] bytes = convertToCsv.getBytes(StandardCharsets.UTF_8);
        InputStream stream = new ByteArrayInputStream(bytes);
        RemoteFileSystemMessage message = new RemoteFileSystemMessage(stream);
        Object result = putGenericAction(env, clientConnector, path, options, message);
        if (!(result instanceof BError)) {
            FtpMetricsUtil.reportBytesTransferred(getRemoteUrl(clientConnector),
                    getProtocol(clientConnector), FtpMetricsUtil.CONTEXT_CLIENT,
                    FtpMetricsUtil.OPERATION_TYPE_PUT, bytes.length);
        }
        return sendTraces(result, env, clientConnector);
    }

    public static Object putBytesAsStream(Environment env, BObject clientConnector, BString path, BStream inputContent,
                                          BString options) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_PUT, path.getValue());
        try {
            InputStream stream = createInputStreamFromIterator(env, inputContent.getIteratorObj());
            RemoteFileSystemMessage message = new RemoteFileSystemMessage(stream);
            return sendTraces(putGenericAction(env, clientConnector, path, options, message),
                    env, clientConnector);
        } catch (Exception e) {
            return sendTraces(FtpUtil.createError(e.getMessage(), FTP_ERROR), env, clientConnector);
        }
    }

    public static Object putCsvAsStream(Environment env, BObject clientConnector, BString path, BStream inputContent,
                                        BString options) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_PUT, path.getValue());
        try {
            InputStream stream = createInputStreamFromIterator(env, inputContent.getIteratorObj());
            RemoteFileSystemMessage message = new RemoteFileSystemMessage(stream);
            return sendTraces(putGenericAction(env, clientConnector, path, options, message),
                    env, clientConnector);
        } catch (Exception e) {
            return sendTraces(FtpUtil.createError(e.getMessage(), FTP_ERROR), env, clientConnector);
        }
    }

    /**
     * Creates an InputStream from a Ballerina iterator using SequenceInputStream.
     */
    private static InputStream createInputStreamFromIterator(Environment environment, BObject iterator) {
        IteratorToInputStream streamIterator = new IteratorToInputStream(environment, iterator);
        return new SequenceInputStream(asEnumeration(streamIterator));
    }

    /**
     * Converts an Iterator to an Enumeration for compatibility with SequenceInputStream.
     */
    private static <T> Enumeration<T> asEnumeration(Iterator<T> iterator) {
        return new Enumeration<T>() {
            @Override
            public boolean hasMoreElements() {
                return iterator.hasNext();
            }

            @Override
            public T nextElement() {
                return iterator.next();
            }
        };
    }

    /**
     * Lightweight adapter that turns a Ballerina iterator into a sequence of InputStreams.
     * Keeps state minimal to reduce nesting and cognitive complexity in the outer method.
     */
    private static final class IteratorToInputStream implements Iterator<InputStream> {
        private final Environment env;
        private final BObject iterator;
        private InputStream nextStream;
        private boolean hasChecked;
        private boolean isFirstRow = true;

        IteratorToInputStream(Environment env, BObject iterator) {
            this.env = env;
            this.iterator = iterator;
        }

        @Override
        public boolean hasNext() {
            if (hasChecked) {
                return nextStream != null;
            }
            nextStream = fetchNextStream();
            hasChecked = true;
            return nextStream != null;
        }

        @Override
        public InputStream next() {
            if (!hasChecked && !hasNext()) {
                throw new NoSuchElementException();
            }
            hasChecked = false;
            InputStream result = nextStream;
            nextStream = null;
            return result;
        }

        private InputStream fetchNextStream() {
            final Object next;
            try {
                next = env.getRuntime().callMethod(iterator, "next", null);
            } catch (Exception e) {
                throw FtpUtil.createError("Failed to read iterator", e, FTP_ERROR);
            }
            if (next == null) {
                return null;
            }
            if (next instanceof BError err) {
                throw FtpUtil.createError("Iterator error: " + err.getMessage(), FTP_ERROR);
            }

            byte[] bytes = toBytes(next);
            if (bytes.length == 0) {
                return null;
            }
            isFirstRow = false;
            return new ByteArrayInputStream(bytes);
        }

        private byte[] toBytes(Object value) {
            // Each element is a record with a 'value' field.
            BMap<BString, Object> streamRecord = (BMap<BString, Object>) value;
            Object val = streamRecord.get(FtpConstants.FIELD_VALUE);

            if (val instanceof BArray array) {
                return bytesFromArray(array);
            }
            BMap<BString, Object> recordValue = (BMap<BString, Object>) val;
            return bytesFromRecord(recordValue, isFirstRow);
        }

        private static byte[] bytesFromArray(BArray array) {
            // If it's a byte[] just return it; else it's CSV row from string[]
            if (array.getElementType().getTag() == TypeTags.BYTE_TAG) {
                return array.getBytes();
            }
            String csvRow = CSVUtils.convertArrayToCsvRow(array) + System.lineSeparator();
            return csvRow.getBytes(StandardCharsets.UTF_8);
        }

        private static byte[] bytesFromRecord(BMap<BString, Object> balRecord, boolean includeHeader) {
            String csvRow = CSVUtils.convertRecordToCsvRow(balRecord, includeHeader) + System.lineSeparator();
            return csvRow.getBytes(StandardCharsets.UTF_8);
        }
    }

    private static Object putGenericAction(Environment env, BObject clientConnector, BString path, BString options,
                                           RemoteFileSystemMessage message) {
        VfsClientConnectorImpl connector = (VfsClientConnectorImpl) clientConnector.
                getNativeData(VFS_CLIENT_CONNECTOR);
        if (connector == null) {
            return FtpUtil.createError(CLIENT_CLOSED_ERROR_MESSAGE, FTP_ERROR);
        }

        // Check circuit breaker before proceeding
        BError cbError = getCircuitBreakerErrorIfOpen(clientConnector);
        if (cbError != null) {
            return cbError;
        }

        return env.yieldAndRun(() -> {
            recordCircuitBreakerRequestStart(clientConnector);
            CompletableFuture<Object> balFuture = new CompletableFuture<>();
            FtpClientListener connectorListener = new FtpClientListener(balFuture, true,
                    remoteFileSystemBaseMessage -> FtpClientHelper.executeGenericAction());
            connector.addListener(connectorListener);
            String filePath = path.getValue();
            if (options.getValue().equals(FtpConstants.WRITE_OPTION_OVERWRITE)) {
                connector.send(message, FtpAction.PUT, filePath, null);
            } else {
                connector.send(message, FtpAction.APPEND, filePath, null);
            }
            return recordCircuitBreakerOutcome(clientConnector, getResult(balFuture));
        });
    }

    public static Object delete(Environment env, BObject clientConnector, BString filePath) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_MANAGE, filePath.getValue());
        return sendTraces(executeSinglePathAction(env, clientConnector, filePath, FtpAction.DELETE, true,
                balFuture -> remoteFileSystemBaseMessage -> {
                    FtpClientHelper.executeGenericAction();
                    return true;
                }), env, clientConnector);
    }

    public static Object isDirectory(Environment env, BObject clientConnector, BString filePath) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_MANAGE, filePath.getValue());
        return sendTraces(executeSinglePathAction(env, clientConnector, filePath, FtpAction.ISDIR, false,
                balFuture -> remoteFileSystemBaseMessage -> {
                    FtpClientHelper.executeIsDirectoryAction(remoteFileSystemBaseMessage, balFuture);
                    return true;
                }), env, clientConnector);
    }

    public static Object list(Environment env, BObject clientConnector, BString filePath) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_MANAGE, filePath.getValue());
        return sendTraces(executeSinglePathAction(env, clientConnector, filePath, FtpAction.LIST, false,
                balFuture -> remoteFileSystemBaseMessage -> {
                    FtpClientHelper.executeListAction(remoteFileSystemBaseMessage, balFuture);
                    return true;
                }), env, clientConnector);
    }

    public static Object mkdir(Environment env, BObject clientConnector, BString path) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_MANAGE, path.getValue());
        return sendTraces(executeSinglePathAction(env, clientConnector, path, FtpAction.MKDIR, true,
                balFuture -> remoteFileSystemBaseMessage -> {
                    FtpClientHelper.executeGenericAction();
                    return true;
                }), env, clientConnector);
    }

    public static Object rename(Environment env, BObject clientConnector, BString origin, BString destination) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_MANAGE,
                origin.getValue(), destination.getValue());
        return sendTraces(
                executeTwoPathAction(env, clientConnector, origin, destination, FtpAction.RENAME),
                env, clientConnector);
    }

    public static Object move(Environment env, BObject clientConnector, BString sourcePath, BString destinationPath) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_MANAGE,
                sourcePath.getValue(), destinationPath.getValue());
        return sendTraces(
                executeTwoPathAction(env, clientConnector, sourcePath, destinationPath, FtpAction.RENAME),
                env, clientConnector);
    }

    public static Object copy(Environment env, BObject clientConnector, BString sourcePath, BString destinationPath) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_MANAGE,
                sourcePath.getValue(), destinationPath.getValue());
        return sendTraces(
                executeTwoPathAction(env, clientConnector, sourcePath, destinationPath, FtpAction.COPY),
                env, clientConnector);
    }

    public static Object exists(Environment env, BObject clientConnector, BString filePath) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_MANAGE, filePath.getValue());
        return sendTraces(executeSinglePathAction(env, clientConnector,
                filePath, FtpAction.EXISTS, false,
                balFuture -> remoteFileSystemBaseMessage -> {
                    FtpClientHelper.executeExistsAction(remoteFileSystemBaseMessage, balFuture);
                    return true;
                }), env, clientConnector
        );
    }

    public static Object rmdir(Environment env, BObject clientConnector, BString filePath) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_MANAGE, filePath.getValue());
        return sendTraces(executeSinglePathAction(env, clientConnector, filePath, FtpAction.RMDIR, true,
                balFuture -> remoteFileSystemBaseMessage -> {
                    FtpClientHelper.executeGenericAction();
                    return true;
                }), env, clientConnector);
    }

    public static Object size(Environment env, BObject clientConnector, BString filePath) {
        FtpTracingUtil.sendMetricsData(env, getRemoteUrl(clientConnector),
                getProtocol(clientConnector), FtpMetricsUtil.OPERATION_TYPE_MANAGE, filePath.getValue());
        return sendTraces(executeSinglePathAction(env, clientConnector, filePath, FtpAction.SIZE, false,
                balFuture -> remoteFileSystemBaseMessage -> {
                    FtpClientHelper.executeSizeAction(remoteFileSystemBaseMessage, balFuture);
                    return true;
                }), env, clientConnector);
    }

    /**
     * Helper method to execute single-path FTP actions.
     *
     * @param env The Ballerina runtime environment
     * @param clientConnector The FTP client connector object
     * @param filePath The file path to operate on
     * @param action The FTP action to execute
     * @param closeInput Whether to close the input stream after the action
     * @param messageHandlerFactory A function that creates a message handler given a CompletableFuture
     * @return The result of the operation or an error
     */
    private static Object executeSinglePathAction(Environment env, BObject clientConnector, BString filePath,
                                                   FtpAction action, boolean closeInput,
                                                   Function<CompletableFuture<Object>,
                                                           Function<RemoteFileSystemBaseMessage, Boolean>>
                                                           messageHandlerFactory) {
        VfsClientConnectorImpl connector = (VfsClientConnectorImpl) clientConnector.getNativeData(VFS_CLIENT_CONNECTOR);
        if (connector == null) {
            return FtpUtil.createError(CLIENT_CLOSED_ERROR_MESSAGE, FTP_ERROR);
        }

        // Check circuit breaker before proceeding
        BError cbError = getCircuitBreakerErrorIfOpen(clientConnector);
        if (cbError != null) {
            return cbError;
        }

        return env.yieldAndRun(() -> {
            recordCircuitBreakerRequestStart(clientConnector);
            CompletableFuture<Object> balFuture = new CompletableFuture<>();
            Function<RemoteFileSystemBaseMessage, Boolean> messageHandler =
                    messageHandlerFactory.apply(balFuture);
            FtpClientListener connectorListener = new FtpClientListener(balFuture, closeInput, messageHandler);
            connector.addListener(connectorListener);
            connector.send(null, action, filePath.getValue(), null);
            Object result = getResult(balFuture);
            return recordCircuitBreakerOutcome(clientConnector, result);
        });
    }

    /**
     * Helper method to execute two-path FTP actions.
     *
     * @param env The Ballerina runtime environment
     * @param clientConnector The FTP client connector object
     * @param sourcePath The source file path
     * @param destinationPath The destination file path
     * @param action The FTP action to execute (RENAME for move, COPY for copy)
     * @return The result of the operation or an error
     */
    private static Object executeTwoPathAction(Environment env, BObject clientConnector, BString sourcePath,
                                                BString destinationPath, FtpAction action) {
        VfsClientConnectorImpl connector = (VfsClientConnectorImpl) clientConnector.getNativeData(VFS_CLIENT_CONNECTOR);
        if (connector == null) {
            return FtpUtil.createError(CLIENT_CLOSED_ERROR_MESSAGE, FTP_ERROR);
        }

        // Check circuit breaker before proceeding
        BError cbError = getCircuitBreakerErrorIfOpen(clientConnector);
        if (cbError != null) {
            return cbError;
        }

        String destinationUrl;
        try {
            destinationUrl = FtpUtil.createUrl(clientConnector, destinationPath.getValue());
        } catch (BallerinaFtpException e) {
            return FtpUtil.createError(e.getMessage(), Error.errorType());
        }
        return env.yieldAndRun(() -> {
            recordCircuitBreakerRequestStart(clientConnector);
            CompletableFuture<Object> balFuture = new CompletableFuture<>();
            FtpClientListener connectorListener = new FtpClientListener(balFuture, true,
                    remoteFileSystemBaseMessage -> FtpClientHelper.executeGenericAction());
            connector.addListener(connectorListener);
            connector.send(null, action, sourcePath.getValue(), destinationUrl);
            Object result = getResult(balFuture);
            return recordCircuitBreakerOutcome(clientConnector, result);
        });
    }

    public static Object getResult(CompletableFuture<Object> balFuture) {
        try {
            return balFuture.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ErrorCreator.createError(e);
        } catch (Throwable throwable) {
            return ErrorCreator.createError(throwable);
        }
    }

    public static void handleStreamEnd(BObject entity, BufferHolder bufferHolder) {
        entity.addNativeData(ENTITY_BYTE_STREAM, null);
        bufferHolder.setTerminal(true);
    }
}
