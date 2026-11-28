
const { createApp } = Vue;

createApp({
    data() {
        return {
            guiche: new URLSearchParams(window.location.search).get("id"),

            tipos: [],
            fila: [],
            atual: null,

            conectado: false,
            consultando: false,
            ocupado: false,
            sessaoInvalida: false,

            mensagem: "",
            houveErro: false,
            erroConsulta: "",

            temporizador: null
        };
    },

    computed: {
        prioritarias() {
            return this.fila.filter(senha => senha.prioridade).length;
        },

        podeOperar() {
            return this.conectado &&
                   !this.ocupado &&
                   !this.consultando &&
                   !this.sessaoInvalida;
        },

        podeChamar() {
            return this.podeOperar &&
                   !this.atual &&
                   this.fila.length > 0;
        }
    },

    mounted() {
        this.carregarEstado();

        this.temporizador = setInterval(() => {
            this.carregarEstado();
        }, 2000);
    },

    beforeUnmount() {
        clearInterval(this.temporizador);
    },

    methods: {
        descreverTipo(tipo) {
            const tipos = {
                C: "Renovação de CNH",
                E: "Emissão de documento",
                LIC: "Licenciamento anual"
            };

            return tipos[tipo] || tipo;
        },

        async requisitar(caminho, opcoes = {}) {
            const headers = { ...opcoes.headers };

            if (this.guiche) {
                headers["X-Guiche-Id"] = String(this.guiche);
            }

            const resposta = await fetch("atendente/" + caminho, {
                ...opcoes,
                headers,
                cache: "no-store"
            });

            const dados = await resposta.json().catch(() => ({}));

            if (!resposta.ok) {

                if (resposta.status === 401 ||
                    dados.erro?.includes("sessão mudou")) {

                    this.sessaoInvalida = true;
                    this.conectado = false;

                    clearInterval(this.temporizador);

                    this.erroConsulta =
                        "Sessão inválida. Retorne à configuração do guichê.";
                }

                throw new Error(
                    dados.erro || "Erro HTTP " + resposta.status
                );
            }

            return dados;
        },

        async carregarEstado(forcar = false) {
            if (this.consultando ||
                (this.ocupado && !forcar) ||
                this.sessaoInvalida) {
                return;
            }

            this.consultando = true;

            try {
                const dados = await this.requisitar("estado");

                this.guiche = String(dados.guiche);
                this.tipos = dados.tipos;
                this.fila = dados.fila;
                this.atual = dados.atual;

                this.conectado = true;
                this.erroConsulta = "";

            } catch (erro) {
                this.conectado = false;

                if (this.sessaoInvalida) {
                    this.erroConsulta =
                        "Sessão inválida. Retorne à configuração do guichê.";
                } else {
                    this.erroConsulta = erro.message;
                }

            } finally {
                this.consultando = false;
            }
        },

        async executar(acao) {
            if (!this.podeOperar) {
                return;
            }

            if (acao === "chamar" && !this.podeChamar) {
                return;
            }

            if (["rechamar", "iniciar", "ausente"].includes(acao) &&
                this.atual?.status !== "CHAMADA") {
                return;
            }

            if (acao === "finalizar" &&
                this.atual?.status !== "EM ATENDIMENTO") {
                return;
            }

            this.ocupado = true;
            this.mensagem = "";
            this.houveErro = false;

            try {
                const opcoes = {
                    method: "POST"
                };

                if (acao !== "chamar") {
                    opcoes.headers = {
                        "Content-Type": "application/json"
                    };

                    opcoes.body = JSON.stringify({
                        codigo: this.atual.codigo
                    });
                }

                const dados = await this.requisitar(acao, opcoes);

                this.mensagem = dados.mensagem;

            } catch (erro) {
                this.houveErro = true;
                this.mensagem = erro.message;

            } finally {
                await this.carregarEstado(true);

                this.ocupado = false;
            }
        }
    }
}).mount("#app");
