package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import database.ConnectionFactory;
import model.Senha;

public class SenhasDao {

    public void salvarSenha(Senha senha) throws SQLException {
        String sql = "INSERT INTO senhas (codigo, prioridade, tipo, emissao) VALUES (?, ?, ?, ?)";

        try (
            Connection conn = ConnectionFactory.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ){
            ps.setString(1, senha.getCodigo());
            ps.setBoolean(2, senha.isPrioridade());
            ps.setString(3, senha.getTipo());

            LocalDateTime emissao = LocalDateTime.now();


            ps.setTimestamp(4, Timestamp.valueOf(emissao));

            ps.executeUpdate();
        } catch (SQLException e){
            throw new RuntimeException("Erro ao salvar senha no banco de dados", e);
        }
    }


    public boolean atualizarStatus(Senha senha, String status, LocalDateTime aberturaGuiche) throws SQLException {
        String sql = " UPDATE senhas SET stat = ? WHERE codigo = ? AND emissao >= ? ";

        try(
            Connection conn = ConnectionFactory.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ){
            ps.setString(1, status);
            ps.setString(2, senha.getCodigo());
            ps.setTimestamp(3, Timestamp.valueOf(aberturaGuiche));

            int linhasAlteradas = ps.executeUpdate();

            return linhasAlteradas > 0;

        }
    }

    public record RegistroSenha(int id, Senha senha) {}

    public List<RegistroSenha> listarAguardando(Connection conn, int idGuiche) throws SQLException {
        String sql = "SELECT s.ID, s.codigo, s.prioridade, s.tipo, s.stat FROM senhas s "
            + "JOIN guiches g ON g.ID = ? WHERE s.stat = 'AGUARDANDO' AND "
            + "((s.tipo = 'C' AND g.atende_cnh = 1) OR "
            + "(s.tipo = 'E' AND g.atende_emissao = 1) OR "
            + "(s.tipo = 'LIC' AND g.atende_lic = 1)) ORDER BY s.emissao, s.ID";
        List<RegistroSenha> senhas = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idGuiche);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    senhas.add(new RegistroSenha(rs.getInt("ID"), lerSenha(rs)));
                }
            }
        }
        return senhas;
    }

    public Senha recuperarSenhaAtual(Connection conn, int idGuiche) throws SQLException {
        String sql = "SELECT codigo, prioridade, tipo, stat FROM senhas "
            + "WHERE guiche_id = ? AND stat IN ('CHAMADA', 'EM ATENDIMENTO') ORDER BY ID LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idGuiche);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lerSenha(rs) : null;
            }
        }
    }

    private Senha lerSenha(ResultSet rs) throws SQLException {
        return new Senha(rs.getString("codigo"), rs.getBoolean("prioridade"),
            rs.getString("tipo"), rs.getString("stat"));
    }

    public boolean chamarSenha(Connection conn, int idSenha, int idGuiche) throws SQLException {
        String sql = "UPDATE senhas SET stat = 'CHAMADA', chamada = CURRENT_TIMESTAMP, guiche_id = ? "
            + "WHERE ID = ? AND stat = 'AGUARDANDO'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idGuiche);
            ps.setInt(2, idSenha);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean iniciarAtendimento(Connection conn, String codigo, int idGuiche) throws SQLException {
        String sql = "UPDATE senhas SET stat = 'EM ATENDIMENTO', inicio_atendimento = CURRENT_TIMESTAMP "
            + "WHERE codigo = ? AND guiche_id = ? AND stat = 'CHAMADA'";
        return atualizarAtendimento(conn, sql, codigo, idGuiche);
    }

    public boolean finalizarAtendimento(Connection conn, String codigo, int idGuiche) throws SQLException {
        String sql = "UPDATE senhas SET stat = 'FINALIZADA', termino_atendimento = CURRENT_TIMESTAMP "
            + "WHERE codigo = ? AND guiche_id = ? AND stat = 'EM ATENDIMENTO'";
        return atualizarAtendimento(conn, sql, codigo, idGuiche);
    }

    public boolean marcarAusente(Connection conn, String codigo, int idGuiche) throws SQLException {
        String sql = "UPDATE senhas SET stat = 'AUSENTE' WHERE codigo = ? AND guiche_id = ? AND stat = 'CHAMADA'";
        return atualizarAtendimento(conn, sql, codigo, idGuiche);
    }

    private boolean atualizarAtendimento(Connection conn, String sql, String codigo, int idGuiche) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, codigo);
            ps.setInt(2, idGuiche);
            int linhas = ps.executeUpdate();
            if (linhas > 1) throw new SQLException("Mais de uma senha ativa foi alterada.");
            return linhas == 1;
        }
    }

    public List<Senha> listar(LocalDateTime aberturaGuiche) throws SQLException {
        String sql = "SELECT codigo, prioridade, tipo, stat, emissao FROM senhas WHERE emissao >= ? LIMIT 10";
        List<Senha> senhas = new ArrayList<>();

        try(
            Connection conn = ConnectionFactory.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ){
            ps.setTimestamp(1, Timestamp.valueOf(aberturaGuiche));
            ResultSet rs = ps.executeQuery();
            while(rs.next()){
                Senha senha = new Senha(
                    rs.getString("codigo"),
                    rs.getBoolean("prioridade"),
                    rs.getString("tipo"),
                    rs.getString("stat")
                );

                senhas.add(senha);
            }

            return senhas;
        }
    }

    public List<Senha> listarAguardandoPorTipo(String tipo) throws SQLException {
        return listarAguardandoPorTipo(tipo, null);
    }

    public List<Senha> listarAguardandoPorTipo(String tipo, LocalDateTime aberturaGuiche)
        throws SQLException {
        String sql = "SELECT codigo, prioridade, tipo, stat FROM senhas "
            + "WHERE tipo = ? AND stat = 'AGUARDANDO'";
        if (aberturaGuiche != null) {
            sql += " AND emissao >= ?";
        }
        sql += " ORDER BY emissao ASC, ID ASC";

        List<Senha> senhas = new ArrayList<>();

        try (
            Connection conn = ConnectionFactory.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, tipo);
            if (aberturaGuiche != null) {
                ps.setTimestamp(2, Timestamp.valueOf(aberturaGuiche));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Senha senha = new Senha(
                        rs.getString("codigo"),
                        rs.getBoolean("prioridade"),
                        rs.getString("tipo"),
                        rs.getString("stat")
                    );

                    senhas.add(senha);
                }
            }
        }

        return senhas;
    }

    public int buscarContadorPrioridade(String tipo) throws SQLException {
        try (Connection conn = ConnectionFactory.getConnection()) {
            return buscarContadorPrioridade(conn, tipo, false);
        }
    }

    public int buscarContadorPrioridade(Connection conn, String tipo, boolean bloquear) throws SQLException {
        String sql = "SELECT prioritarias_consecutivas FROM controle_fila WHERE tipo = ?";
        if (bloquear) sql += " FOR UPDATE";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tipo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("prioritarias_consecutivas");
            }
        }
        throw new SQLException("Tipo de atendimento não cadastrado.");
    }

    public void atualizarContadorPrioridade(String tipo, int contador) throws SQLException {
        try (Connection conn = ConnectionFactory.getConnection()) {
            atualizarContadorPrioridade(conn, tipo, contador);
        }
    }

    public void atualizarContadorPrioridade(Connection conn, String tipo, int contador) throws SQLException {
        String sql = "UPDATE controle_fila SET prioritarias_consecutivas = ? WHERE tipo = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, contador);
            ps.setString(2, tipo);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Tipo de atendimento não encontrado.");
            }
        }
    }
}
