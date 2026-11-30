
# Sistema Poupatempo - Versão apresentação

Miniprojeto de Desenvolvimento Web da UFSCar para gerenciamento de filas de atendimento do Poupatempo. Versão para uma apresentação programada para dia 01/12/2026.

## Funcionalidades

- Emissão de senhas normais e prioritárias para CNH, emissão de documentos e licenciamento.
- Configuração dos serviços de cada guichê.
- Seleção automática de senhas por ordem de chegada e prioridade.
- Chamada, rechamada, início, finalização e registro de ausência.
- Consulta da fila e estimativa de pessoas na frente.
- Painel atualizado automaticamente com a chamada atual e as cinco anteriores.

## Tecnologias

Java, Jakarta Servlet 6.0, HTML, CSS, JavaScript, Vue.js 3, AJAX, MySQL, JDBC, Gson, Maven, Tomcat e JUnit 4.

## Arquitetura

MVC, com Services para regras de negócio, DAOs para acesso ao banco, DTOs para transferência de dados e Observer para notificação do painel.

- `src/main/java/`: controllers, models, services, DAOs, DTOs, conexão e Observer.
- `src/main/webapp/`: HTML, CSS e JavaScript.
- `src/test/`: testes.
- `pom.xml`: configuração do Maven.
- `web_mp2.sql`: estrutura do banco.

## Como executar

Requisitos: JDK 17 ou superior recomendado, Maven, Tomcat 10.1 e MySQL (ou XAMPP).

1. Inicie o MySQL, crie o banco `web_mp2` e importe `web_mp2.sql`.
2. Ajuste a conexão em `src/main/java/database/ConnectionFactory.java`, se necessário. 
3. Na raiz do projeto, execute:

   ```bash
   mvn clean package -DskipTests
   ```

4. Copie `target/demo.war` para a pasta `webapps` do Tomcat e inicie o servidor.
5. Acesse as interfaces:
   - Usuário: http://localhost:8080/demo/user.html
   - Atendente: http://localhost:8080/demo/guiche.html
   - Painel: http://localhost:8080/demo/painel.html



## Especificação da apresentação

O web_mp2.sql começa com 5 senhas adicionadas com data de emissão para 01/12/2026, as 12:00 horas.
Isso faz com que um guiche aberto antes deste horario considere as senhas geradas ali.
Também o arquivo Senhas.java é modificado para que o seu contador de gerador de código comece em 5. 


## Integrantes

- Felipe Pregnolatto Melo
- Jean Lucas Rocha dos Santos