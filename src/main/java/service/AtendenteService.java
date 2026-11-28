package service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import dao.GuichesDao;
import dao.SenhasDao;
import dao.SenhasDao.RegistroSenha;
import database.ConnectionFactory;
import dto.GuicheDto;
import model.Guiche;
import model.Senha;

public class AtendenteService {

    private final SenhasDao senhasDao = new SenhasDao();
    private final GuichesDao guichesDao = new GuichesDao();

    private final Guiche guiche;

    public AtendenteService(int id, boolean C, boolean E, boolean LIC){
        guiche = new Guiche(id, C, E, LIC);
    }

    public AtendenteService(int id) throws SQLException{
        GuicheDto dto = guichesDao.recuperarGuiche(id);
        if (dto == null || dto.abertura() == null)
            throw new IllegalStateException("Guichê não iniciado.");

        guiche = new Guiche(id, dto.atende_cnh(), dto.atende_emissao(), dto.atende_lic(), dto.abertura());
    }

    public boolean abrirGuiche(){
        if (guiche.getQtdTipos() == 0)
            throw new IllegalStateException("Escolha pelo menos um tipo de atendimento.");
        try{
            return executarTransacao((conn, contador) -> {
                if (senhasDao.recuperarSenhaAtual(conn, guiche.getId()) != null) {
                    GuicheDto dto = guichesDao.recuperarGuiche(conn, guiche.getId());
                    if (dto.atende_cnh() == guiche.isCNH() && dto.atende_emissao() == guiche.isEmissao()
                        && dto.atende_lic() == guiche.isLic()) return true;
                    throw new IllegalStateException("Finalize a senha atual antes de reconfigurar o guichê.");
                }
                guichesDao.abrirGuiche(conn, guiche);
                return true;
            });
        }catch (SQLException e){
            return false;
        }
    }

    public Senha chamarSenha() throws SQLException {
        return executarTransacao((conn, contadorPrioridade) -> {
            if (senhasDao.recuperarSenhaAtual(conn, guiche.getId()) != null)
                throw new IllegalStateException("O guichê já possui uma senha ativa.");

            while (true) {
                List<RegistroSenha> fila = senhasDao.listarAguardando(conn, guiche.getId());
                if (fila.isEmpty()) return null;

                RegistroSenha registro = selecionarProxima(fila, contadorPrioridade);
                Senha senha = registro.senha();

                if (senhasDao.chamarSenha(conn, registro.id(), guiche.getId())) {
                    senha.setStatus("CHAMADA");
                    int proximoContador = senha.isPrioridade() ? Math.min(contadorPrioridade + 1, 2) : 0;
                    guichesDao.atualizarContadorPrioridade(conn, guiche.getId(), proximoContador);

                    int contadorTipo = senhasDao.buscarContadorPrioridade(conn, senha.getTipo(), true);
                    int proximoTipo = senha.isPrioridade() ? Math.min(contadorTipo + 1, 2) : 0;
                    senhasDao.atualizarContadorPrioridade(conn, senha.getTipo(), proximoTipo);
                    return senha;
                }
            }
        });
    }

    static RegistroSenha selecionarProxima(List<RegistroSenha> fila, int contadorPrioridade) {
        boolean prioridadeEsperada = contadorPrioridade < 2;
        for (int prioridadePasso = 0; prioridadePasso < 2; prioridadePasso++) {
            boolean prioridadeAtual = prioridadePasso == 0 ? prioridadeEsperada : !prioridadeEsperada;
            for (RegistroSenha registro : fila) {
                if (registro.senha().isPrioridade() == prioridadeAtual)
                    return registro;
            }
        }
        return null;
    }

    public List<Senha> listar() throws SQLException {
        try (Connection conn = ConnectionFactory.getConnection()) {
            List<Senha> senhas = new ArrayList<>();
            for (RegistroSenha registro : senhasDao.listarAguardando(conn, guiche.getId()))
                senhas.add(registro.senha());
            return senhas;
        }
    }

    public Senha atual() throws SQLException {
        try (Connection conn = ConnectionFactory.getConnection()) {
            return senhasDao.recuperarSenhaAtual(conn, guiche.getId());
        }
    }

    public List<String> tipos() {
        List<String> tipos = new ArrayList<>();
        if (guiche.isCNH()) tipos.add("C");
        if (guiche.isEmissao()) tipos.add("E");
        if (guiche.isLic()) tipos.add("LIC");
        return tipos;
    }

    public Senha rechamar(String codigo) throws SQLException {
        return executarTransacao((conn, contador) -> {
            Senha senha = senhasDao.recuperarSenhaAtual(conn, guiche.getId());
            if (senha == null || !senha.getCodigo().equals(codigo) || !"CHAMADA".equals(senha.getStatus()))
                throw new IllegalStateException("Somente a senha chamada pode ser rechamada.");
            return senha;
        });
    }

    public void iniciarAtendimento(String codigo) throws SQLException{
        executarTransacao((conn, contador) -> {
            if (!senhasDao.iniciarAtendimento(conn, codigo, guiche.getId()))
                throw new IllegalStateException("A senha não está disponível para iniciar o atendimento.");
            return null;
        });
    }

    public void finalizarAtendimento(String codigo) throws SQLException {
        executarTransacao((conn, contador) -> {
            if (!senhasDao.finalizarAtendimento(conn, codigo, guiche.getId()))
                throw new IllegalStateException("A senha não está em atendimento neste guichê.");
            return null;
        });
    }

    public void marcarAusente(String codigo) throws SQLException {
        executarTransacao((conn, contador) -> {
            if (!senhasDao.marcarAusente(conn, codigo, guiche.getId()))
                throw new IllegalStateException("A senha não está em chamada neste guichê.");
            return null;
        });
    }

    @FunctionalInterface
    private interface Operacao<T> {
        T executar(Connection conn, int contador) throws SQLException;
    }

    private <T> T executarTransacao(Operacao<T> operacao) throws SQLException {
        try (Connection conn = ConnectionFactory.getConnection()) {
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            conn.setAutoCommit(false);
            try {
                int contador = guichesDao.bloquearGuiche(conn, guiche.getId());
                T resultado = operacao.executar(conn, contador);
                conn.commit();
                return resultado;
            } catch (SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException erroRollback) {
                    e.addSuppressed(erroRollback);
                }
                throw e;
            }
        }
    }
}
