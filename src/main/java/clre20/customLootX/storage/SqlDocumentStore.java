package clre20.customLootX.storage;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.Consumer;

/**
 * SQLite / MySQL 儲存。只使用一條連線，所有存取以 synchronized 串行化
 * (寫入本來就集中在 CustomLootX-IO 單一背景執行緒)，不需要連線池。
 * <p>
 * 資料表：{@code <prefix>documents(server, id, data, updated)}；
 * 玩家資料的 server 欄固定為 {@code *} (多台伺服器共用)，其餘運行資料用 server-id 區分。
 */
public final class SqlDocumentStore implements DocumentStore {

    private static final String SHARED = "*";

    private final boolean mysql;
    private final String url;
    private final Properties props;
    private final String table;
    private final String serverId;
    private final Consumer<String> warn;
    private Connection connection;

    private SqlDocumentStore(boolean mysql, String url, Properties props, String tablePrefix, String serverId, Consumer<String> warn) {
        this.mysql = mysql;
        this.url = url;
        this.props = props;
        this.table = tablePrefix + "documents";
        this.serverId = serverId;
        this.warn = warn;
    }

    public static SqlDocumentStore sqlite(java.io.File file, String tablePrefix, String serverId, Consumer<String> warn) throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite driver (org.sqlite.JDBC) not found", e);
        }
        java.io.File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        SqlDocumentStore s = new SqlDocumentStore(false, "jdbc:sqlite:" + file.getAbsolutePath(), new Properties(), tablePrefix, serverId, warn);
        s.init();
        return s;
    }

    public static SqlDocumentStore mysql(String host, int port, String database, String user, String password,
                                         String extra, String tablePrefix, String serverId, Consumer<String> warn) throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL driver (com.mysql.cj.jdbc.Driver) not found", e);
        }
        Properties p = new Properties();
        p.setProperty("user", user == null ? "" : user);
        p.setProperty("password", password == null ? "" : password);
        String url = "jdbc:mysql://" + host + ":" + port + "/" + database + (extra == null || extra.isBlank() ? "" : "?" + extra);
        SqlDocumentStore s = new SqlDocumentStore(true, url, p, tablePrefix, serverId, warn);
        s.init();
        return s;
    }

    private void init() throws SQLException {
        try (Statement st = conn().createStatement()) {
            if (mysql) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS " + table + " ("
                        + "server VARCHAR(64) NOT NULL, id VARCHAR(128) NOT NULL, data LONGTEXT NOT NULL, updated BIGINT NOT NULL, "
                        + "PRIMARY KEY (server, id)) DEFAULT CHARSET=utf8mb4");
            } else {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS " + table + " ("
                        + "server TEXT NOT NULL, id TEXT NOT NULL, data TEXT NOT NULL, updated INTEGER NOT NULL, "
                        + "PRIMARY KEY (server, id))");
                st.execute("PRAGMA journal_mode=WAL");
                st.execute("PRAGMA synchronous=NORMAL");
            }
        }
    }

    private Connection conn() throws SQLException {
        Connection c = connection;
        if (c != null) {
            try {
                if (!c.isClosed() && (!mysql || c.isValid(2))) return c;
            } catch (SQLException ignored) {
            }
            try {
                c.close();
            } catch (SQLException ignored) {
            }
        }
        connection = DriverManager.getConnection(url, props);
        return connection;
    }

    private String serverOf(String id) {
        return StorageIds.isShared(id) ? SHARED : serverId;
    }

    @Override
    public String type() {
        return mysql ? "mysql" : "sqlite";
    }

    @Override
    public synchronized YamlConfiguration load(String id) {
        YamlConfiguration yaml = new YamlConfiguration();
        if (!StorageIds.isValid(id)) return yaml;
        try (PreparedStatement ps = conn().prepareStatement("SELECT data FROM " + table + " WHERE server=? AND id=?")) {
            ps.setString(1, serverOf(id));
            ps.setString(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String data = rs.getString(1);
                    if (data != null && !data.isEmpty()) {
                        yaml.loadFromString(data);
                    }
                }
            }
        } catch (SQLException | InvalidConfigurationException e) {
            warn.accept(clre20.customLootX.config.Lang.t("storage.sql-error", "action", "load", "id", id, "error", e.getMessage()));
        }
        return yaml;
    }

    @Override
    public synchronized boolean exists(String id) {
        if (!StorageIds.isValid(id)) return false;
        try (PreparedStatement ps = conn().prepareStatement("SELECT 1 FROM " + table + " WHERE server=? AND id=?")) {
            ps.setString(1, serverOf(id));
            ps.setString(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            warn.accept(clre20.customLootX.config.Lang.t("storage.sql-error", "action", "exists", "id", id, "error", e.getMessage()));
            return false;
        }
    }

    @Override
    public synchronized void save(String id, YamlConfiguration yaml) throws IOException {
        if (!StorageIds.isValid(id)) throw new IOException("invalid document id: " + id);
        String sql = mysql
                ? "INSERT INTO " + table + " (server, id, data, updated) VALUES (?,?,?,?) ON DUPLICATE KEY UPDATE data=VALUES(data), updated=VALUES(updated)"
                : "INSERT INTO " + table + " (server, id, data, updated) VALUES (?,?,?,?) ON CONFLICT(server, id) DO UPDATE SET data=excluded.data, updated=excluded.updated";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, serverOf(id));
            ps.setString(2, id);
            ps.setString(3, yaml.saveToString());
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    @Override
    public synchronized void delete(String id) {
        if (!StorageIds.isValid(id)) return;
        try (PreparedStatement ps = conn().prepareStatement("DELETE FROM " + table + " WHERE server=? AND id=?")) {
            ps.setString(1, serverOf(id));
            ps.setString(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            warn.accept(clre20.customLootX.config.Lang.t("storage.sql-error", "action", "delete", "id", id, "error", e.getMessage()));
        }
    }

    @Override
    public synchronized List<String> list(String prefix) {
        List<String> out = new ArrayList<>();
        if (!StorageIds.PLAYER_PREFIX.equals(prefix) && !StorageIds.RUNTIME_PREFIX.equals(prefix)) return out;
        String server = StorageIds.PLAYER_PREFIX.equals(prefix) ? SHARED : serverId;
        try (PreparedStatement ps = conn().prepareStatement("SELECT id FROM " + table + " WHERE server=? AND id LIKE ?")) {
            ps.setString(1, server);
            ps.setString(2, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString(1);
                    if (StorageIds.isValid(id)) out.add(id);
                }
            }
        } catch (SQLException e) {
            warn.accept(clre20.customLootX.config.Lang.t("storage.sql-error", "action", "list", "id", prefix, "error", e.getMessage()));
        }
        return out;
    }

    @Override
    public synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
            connection = null;
        }
    }
}
