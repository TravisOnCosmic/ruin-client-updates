package client.ashido.base.proxy;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Authenticator;
import java.net.IDN;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.Proxy;
import java.net.Socket;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;

/** Shared authenticated SOCKS5 configuration for HTTP and Minecraft connections. */
public final class ProxyManager
{
    private static volatile Settings settings;

    private ProxyManager()
    {
    }

    public static synchronized void configure(String host, int port, String username, String password)
    {
        String cleanHost = host == null ? "" : host.trim();
        if (cleanHost.isEmpty()) throw new IllegalArgumentException("Proxy host is required");
        if (port < 1 || port > 65535) throw new IllegalArgumentException("Proxy port must be between 1 and 65535");

        final Settings configured = new Settings(cleanHost, port,
                username == null ? "" : username, password == null ? "" : password);
        settings = configured;

        Authenticator.setDefault(new Authenticator()
        {
            protected PasswordAuthentication getPasswordAuthentication()
            {
                return "SOCKS5".equalsIgnoreCase(getRequestingProtocol()) && !configured.username.isEmpty()
                        ? new PasswordAuthentication(configured.username, configured.password.toCharArray()) : null;
            }
        });
    }

    public static synchronized void clear()
    {
        settings = null;
        Authenticator.setDefault(null);
    }

    public static boolean isEnabled()
    {
        return settings != null;
    }

    public static String getDisplayAddress()
    {
        Settings current = settings;
        return current == null ? "" : current.host + ":" + current.port;
    }

    public static Proxy getJavaProxy()
    {
        Settings current = settings;
        return current == null ? Proxy.NO_PROXY
                : new Proxy(Proxy.Type.SOCKS, InetSocketAddress.createUnresolved(current.host, current.port));
    }

    public static SocketChannel connect(String destinationHost, int destinationPort, int timeoutMillis)
            throws IOException
    {
        Settings current = settings;
        if (current == null) throw new IllegalStateException("No proxy is configured");

        SocketChannel channel = SocketChannel.open();
        Socket socket = channel.socket();

        try
        {
            channel.configureBlocking(true);
            socket.connect(new InetSocketAddress(current.host, current.port), timeoutMillis);
            socket.setSoTimeout(timeoutMillis);
            negotiate(socket, current, destinationHost, destinationPort);
            socket.setSoTimeout(0);
            socket.setTcpNoDelay(true);
            channel.configureBlocking(false);
            return channel;
        }
        catch (IOException | RuntimeException exception)
        {
            try { channel.close(); } catch (IOException ignored) { }
            throw exception;
        }
    }

    private static void negotiate(Socket socket, Settings current, String destinationHost,
                                  int destinationPort) throws IOException
    {
        DataInputStream input = new DataInputStream(socket.getInputStream());
        DataOutputStream output = new DataOutputStream(socket.getOutputStream());
        boolean hasCredentials = !current.username.isEmpty();

        output.write(new byte[] {5, 1, (byte)(hasCredentials ? 2 : 0)});
        output.flush();
        require(input.readUnsignedByte(), 5, "greeting version");
        int method = input.readUnsignedByte();
        if (method == 255) throw new IOException("Proxy rejected all SOCKS5 authentication methods");
        if (method == 2) authenticate(input, output, current);
        else if (method != 0) throw new IOException("Proxy selected unsupported SOCKS5 authentication method " + method);
        else if (hasCredentials) throw new IOException("Proxy did not accept username/password authentication");

        sendConnect(output, destinationHost, destinationPort);
        readConnectResponse(input);
    }

    private static void authenticate(DataInputStream input, DataOutputStream output, Settings current)
            throws IOException
    {
        byte[] username = current.username.getBytes(StandardCharsets.UTF_8);
        byte[] password = current.password.getBytes(StandardCharsets.UTF_8);
        if (username.length == 0 || username.length > 255 || password.length > 255)
            throw new IOException("SOCKS5 credentials must each fit in 255 bytes");

        output.writeByte(1);
        output.writeByte(username.length);
        output.write(username);
        output.writeByte(password.length);
        output.write(password);
        output.flush();
        require(input.readUnsignedByte(), 1, "authentication version");
        if (input.readUnsignedByte() != 0) throw new IOException("SOCKS5 username or password was rejected");
    }

    private static void sendConnect(DataOutputStream output, String destinationHost, int destinationPort)
            throws IOException
    {
        if (destinationPort < 1 || destinationPort > 65535) throw new IOException("Invalid destination port");
        String host = destinationHost == null ? "" : destinationHost.trim();
        if (host.startsWith("[") && host.endsWith("]")) host = host.substring(1, host.length() - 1);
        byte[] domain = IDN.toASCII(host).getBytes(StandardCharsets.US_ASCII);
        if (domain.length == 0 || domain.length > 255) throw new IOException("Invalid destination hostname");

        output.write(new byte[] {5, 1, 0, 3});
        output.writeByte(domain.length);
        output.write(domain);
        output.writeShort(destinationPort);
        output.flush();
    }

    private static void readConnectResponse(DataInputStream input) throws IOException
    {
        require(input.readUnsignedByte(), 5, "connect response version");
        int status = input.readUnsignedByte();
        input.readUnsignedByte();
        int type = input.readUnsignedByte();
        if (status != 0) throw new IOException("SOCKS5 proxy could not reach the server: " + describe(status));

        int length;
        if (type == 1) length = 4;
        else if (type == 4) length = 16;
        else if (type == 3) length = input.readUnsignedByte();
        else throw new IOException("SOCKS5 proxy returned an invalid address type");
        for (int i = 0; i < length + 2; ++i) input.readUnsignedByte();
    }

    private static void require(int actual, int expected, String stage) throws IOException
    {
        if (actual != expected) throw new IOException("Invalid SOCKS5 " + stage + ": " + actual);
    }

    private static String describe(int status)
    {
        switch (status)
        {
            case 1: return "general failure";
            case 2: return "connection blocked by proxy rules";
            case 3: return "network unreachable";
            case 4: return "host unreachable";
            case 5: return "destination refused connection";
            case 6: return "TTL expired";
            case 7: return "command unsupported";
            case 8: return "address type unsupported";
            default: return "status " + status;
        }
    }

    private static final class Settings
    {
        private final String host;
        private final int port;
        private final String username;
        private final String password;

        private Settings(String host, int port, String username, String password)
        {
            this.host = host;
            this.port = port;
            this.username = username;
            this.password = password;
        }
    }
}
