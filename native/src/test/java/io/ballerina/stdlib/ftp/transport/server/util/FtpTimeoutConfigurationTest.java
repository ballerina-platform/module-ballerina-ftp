
package io.ballerina.stdlib.ftp.transport.server.util;

import io.ballerina.runtime.api.creators.ValueCreator;
import io.ballerina.runtime.api.utils.StringUtils;
import io.ballerina.runtime.api.values.BMap;
import io.ballerina.stdlib.ftp.util.FtpConstants;
import io.ballerina.stdlib.ftp.util.FtpUtil;
import org.apache.commons.vfs2.FileSystemOptions;
import org.apache.commons.vfs2.provider.ftp.FtpFileSystemConfigBuilder;
import org.apache.commons.vfs2.provider.ftps.FtpsFileSystemConfigBuilder;
import org.apache.commons.vfs2.provider.sftp.SftpFileSystemConfigBuilder;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.testng.Assert.assertEquals;

public class FtpTimeoutConfigurationTest {

    @Test
    public void testFtpDefaultsWhenSocketConfigIsOmitted() throws Exception {
        BMap<Object, Object> config = createConfig();
        Map<String, Object> properties = createProperties("ftp://localhost/");

        FtpUtil.extractTimeoutConfigurations(config, properties, FtpConstants.SCHEME_FTP);

        FileSystemOptions options = FileTransportUtils.attachFileSystemOptions(properties);
        FtpFileSystemConfigBuilder builder = FtpFileSystemConfigBuilder.getInstance();

        assertEquals(builder.getDataTimeoutDuration(options), Duration.ofSeconds(120),
                "FTP data timeout should default to 120 seconds");
        assertEquals(builder.getSoTimeoutDuration(options), Duration.ofSeconds(60),
                "FTP socket timeout should default to 60 seconds");
    }

    @Test
    public void testSftpDefaultWhenSocketConfigIsOmitted() throws Exception {
        BMap<Object, Object> config = createConfig();
        Map<String, Object> properties = createProperties("sftp://localhost/");

        FtpUtil.extractTimeoutConfigurations(config, properties, FtpConstants.SCHEME_SFTP);

        FileSystemOptions options = FileTransportUtils.attachFileSystemOptions(properties);
        SftpFileSystemConfigBuilder builder = SftpFileSystemConfigBuilder.getInstance();

        assertEquals(builder.getSessionTimeout(options), Duration.ofSeconds(300),
                "SFTP session timeout should default to 300 seconds");
    }

    @Test
    public void testExplicitFtpTimeoutsArePreserved() throws Exception {
        BMap<Object, Object> config = createConfig();
        BMap<Object, Object> socketConfig = createSocketConfig();
        socketConfig.put(StringUtils.fromString(FtpConstants.FTP_DATA_TIMEOUT),
                ValueCreator.createDecimalValue("90.0"));
        socketConfig.put(StringUtils.fromString(FtpConstants.FTP_SOCKET_TIMEOUT),
                ValueCreator.createDecimalValue("45.0"));
        socketConfig.put(StringUtils.fromString(FtpConstants.SFTP_SESSION_TIMEOUT),
                ValueCreator.createDecimalValue("300.0"));
        config.put(StringUtils.fromString(FtpConstants.SOCKET_CONFIG), socketConfig);

        Map<String, Object> properties = createProperties("ftp://localhost/");

        FtpUtil.extractTimeoutConfigurations(config, properties, FtpConstants.SCHEME_FTP);

        FileSystemOptions options = FileTransportUtils.attachFileSystemOptions(properties);
        FtpFileSystemConfigBuilder builder = FtpFileSystemConfigBuilder.getInstance();

        assertEquals(builder.getDataTimeoutDuration(options), Duration.ofSeconds(90),
                "Explicit FTP data timeout should be preserved");
        assertEquals(builder.getSoTimeoutDuration(options), Duration.ofSeconds(45),
                "Explicit FTP socket timeout should be preserved");
    }

    @Test
    public void testExplicitSftpSessionTimeoutIsPreserved() throws Exception {
        BMap<Object, Object> config = createConfig();
        BMap<Object, Object> socketConfig = createSocketConfig();
        socketConfig.put(StringUtils.fromString(FtpConstants.SFTP_SESSION_TIMEOUT),
                ValueCreator.createDecimalValue("150.0"));
        socketConfig.put(StringUtils.fromString(FtpConstants.FTP_DATA_TIMEOUT),
                ValueCreator.createDecimalValue("120.0"));
        socketConfig.put(StringUtils.fromString(FtpConstants.FTP_SOCKET_TIMEOUT),
                ValueCreator.createDecimalValue("60.0"));
        config.put(StringUtils.fromString(FtpConstants.SOCKET_CONFIG), socketConfig);

        Map<String, Object> properties = createProperties("sftp://localhost/");

        FtpUtil.extractTimeoutConfigurations(config, properties, FtpConstants.SCHEME_SFTP);

        FileSystemOptions options = FileTransportUtils.attachFileSystemOptions(properties);
        SftpFileSystemConfigBuilder builder = SftpFileSystemConfigBuilder.getInstance();

        assertEquals(builder.getSessionTimeout(options), Duration.ofSeconds(150),
                "Explicit SFTP session timeout should be preserved");
    }

    @Test
    public void testFtpsDefaultDataTimeoutIsPreserved() throws Exception {
        BMap<Object, Object> config = createConfig();
        Map<String, Object> properties = createProperties("ftps://localhost/");

        FtpUtil.extractTimeoutConfigurations(config, properties, FtpConstants.SCHEME_FTPS);

        FileSystemOptions options = FileTransportUtils.attachFileSystemOptions(properties);
        FtpsFileSystemConfigBuilder builder = FtpsFileSystemConfigBuilder.getInstance();

        assertEquals(builder.getDataTimeoutDuration(options), Duration.ofSeconds(15),
                "FTPS data timeout should retain its existing 15-second default");
    }

    @SuppressWarnings("unchecked")
    private BMap<Object, Object> createConfig() {
        BMap<Object, Object> config = (BMap<Object, Object>) (BMap) ValueCreator.createMapValue();
        config.put(StringUtils.fromString(FtpConstants.CONNECT_TIMEOUT),
                ValueCreator.createDecimalValue("10.0"));
        return config;
    }

    @SuppressWarnings("unchecked")
    private BMap<Object, Object> createSocketConfig() {
        return (BMap<Object, Object>) (BMap) ValueCreator.createMapValue();
    }

    private Map<String, Object> createProperties(String uri) {
        Map<String, Object> properties = new HashMap<>();
        properties.put(FtpConstants.URI, uri);
        return properties;
    }
}
