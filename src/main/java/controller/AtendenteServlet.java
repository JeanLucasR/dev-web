package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import java.util.LinkedHashMap;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import service.AtendenteService;
import service.PainelService;
import model.Senha;
import dto.ChamadaDto;
import observer.ChamadaSubject;

@WebServlet("/atendente/*")
public class AtendenteServlet extends HttpServlet {
    private final Gson gson = new GsonBuilder().serializeNulls().create();
    private final ChamadaSubject chamadas = ChamadaSubject.getInstancia();
    private final PainelService painel = PainelService.getInstancia();

    @Override public void init() { chamadas.adicionarObserver(painel); }
    @Override public void destroy() { chamadas.removerObserver(painel); super.destroy(); }

    private void responder(HttpServletResponse resp, int status, Object dados) throws IOException {
        resp.setStatus(status);
        gson.toJson(dados, resp.getWriter());
    }

    private Integer sessao(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        HttpSession sessao = req.getSession(false);
        if (sessao == null || !(sessao.getAttribute("id") instanceof Integer)) {
            responder(resp, 401, Map.of("erro", "Guichê não iniciado."));
            return null;
        }
        int id = (Integer) sessao.getAttribute("id");
        // Evita que uma aba antiga opere outro guichê após mudança de sessão.
        String esperado = req.getHeader("X-Guiche-Id");
        if (esperado != null && !esperado.equals(String.valueOf(id))) {
            responder(resp, 409, Map.of("erro", "O guichê desta sessão mudou. Abra novamente a tela de inicialização."));
            return null;
        }
        return id;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer id = sessao(req, resp);
        if (id == null) return;
        try {
            AtendenteService service = new AtendenteService(id);
            if ("/listar".equals(req.getPathInfo())) {
                responder(resp, 200, service.listar());
            } else if ("/estado".equals(req.getPathInfo())) {
                Map<String, Object> estado = new LinkedHashMap<>();
                estado.put("guiche", id);
                estado.put("tipos", service.tipos());
                estado.put("atual", service.atual());
                estado.put("fila", service.listar());
                responder(resp, 200, estado);
            } else responder(resp, 404, Map.of("erro", "Operação não encontrada."));
        } catch (IllegalStateException e) {
            responder(resp, 409, Map.of("erro", e.getMessage()));
        } catch (SQLException e) {
            log("Erro ao consultar atendimento", e);
            responder(resp, 500, Map.of("erro", "Não foi possível consultar o atendimento."));
        }
    }

    private String lerCodigo(HttpServletRequest req) throws IOException {
        JsonElement entrada = JsonParser.parseReader(req.getReader());
        if (!entrada.isJsonObject()) throw new IllegalArgumentException("Informe o código da senha.");
        JsonElement codigo = entrada.getAsJsonObject().get("codigo");
        if (codigo == null || !codigo.isJsonPrimitive() || !codigo.getAsJsonPrimitive().isString() || codigo.getAsString().isBlank())
            throw new IllegalArgumentException("Informe o código da senha.");
        return codigo.getAsString();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer id = sessao(req, resp);
        if (id == null) return;
        try {
            AtendenteService service = new AtendenteService(id);
            String caminho = req.getPathInfo();
            if ("/chamar".equals(caminho)) {
                Senha senha = service.chamarSenha();
                if (senha == null) { responder(resp, 404, Map.of("erro", "Não há senhas compatíveis na fila.")); return; }
                chamadas.notificar(new ChamadaDto(senha.getCodigo(), id));
                responder(resp, 200, Map.of("mensagem", "Senha chamada", "senha", senha.getCodigo()));
            } else if ("/rechamar".equals(caminho)) {
                Senha senha = service.rechamar(lerCodigo(req));
                chamadas.notificar(new ChamadaDto(senha.getCodigo(), id));
                responder(resp, 200, Map.of("mensagem", "Senha chamada novamente"));
            } else if ("/iniciar".equals(caminho)) {
                service.iniciarAtendimento(lerCodigo(req));
                responder(resp, 200, Map.of("mensagem", "Atendimento iniciado"));
            } else if ("/finalizar".equals(caminho)) {
                service.finalizarAtendimento(lerCodigo(req));
                responder(resp, 200, Map.of("mensagem", "Atendimento concluído"));
            } else if ("/ausente".equals(caminho)) {
                service.marcarAusente(lerCodigo(req));
                responder(resp, 200, Map.of("mensagem", "Senha marcada como ausente"));
            } else responder(resp, 404, Map.of("erro", "Operação não encontrada."));
        } catch (JsonParseException | IllegalArgumentException e) {
            responder(resp, 400, Map.of("erro", "Solicitação inválida."));
        } catch (IllegalStateException e) {
            responder(resp, 409, Map.of("erro", e.getMessage()));
        } catch (SQLException e) {
            log("Erro ao executar atendimento", e);
            responder(resp, 500, Map.of("erro", "Não foi possível executar a operação."));
        }
    }
}
