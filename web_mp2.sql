--
-- Banco de dados: `web_mp2`
--

-- --------------------------------------------------------

--
-- Estrutura para tabela `controle_fila`
--

CREATE TABLE `controle_fila` (
  `tipo` varchar(20) NOT NULL,
  `prioritarias_consecutivas` int(11) NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Despejando dados para a tabela `controle_fila`
--

INSERT INTO `controle_fila` (`tipo`, `prioritarias_consecutivas`) VALUES
('C', 0),
('E', 0),
('LIC', 0);

-- --------------------------------------------------------

--
-- Estrutura para tabela `guiches`
--

CREATE TABLE `guiches` (
  `ID` int(11) NOT NULL,
  `atende_cnh` tinyint(1) DEFAULT NULL,
  `atende_emissao` tinyint(1) DEFAULT NULL,
  `atende_lic` tinyint(1) DEFAULT NULL,
  `abertura` datetime DEFAULT NULL,
  `prioritarias_consecutivas` int NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Despejando dados para a tabela `guiches`
--

INSERT INTO `guiches` (`ID`, `atende_cnh`, `atende_emissao`, `atende_lic`, `abertura`) VALUES
(1, NULL, NULL, NULL, NULL),
(2, NULL, NULL, NULL, NULL);

-- --------------------------------------------------------

--
-- Estrutura para tabela `senhas`
--

CREATE TABLE `senhas` (
  `ID` int(11) NOT NULL,
  `codigo` varchar(20) DEFAULT NULL,
  `prioridade` tinyint(1) DEFAULT NULL,
  `tipo` varchar(20) DEFAULT NULL,
  `stat` varchar(50) DEFAULT 'AGUARDANDO',
  `emissao` datetime DEFAULT NULL,
  `chamada` datetime DEFAULT NULL,
  `inicio_atendimento` datetime DEFAULT NULL,
  `termino_atendimento` datetime DEFAULT NULL,
  `guiche_id` int DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;



--
-- Índices para tabelas despejadas
--

--
-- Índices de tabela `controle_fila`
--
ALTER TABLE `controle_fila`
  ADD PRIMARY KEY (`tipo`);

--
-- Índices de tabela `guiches`
--
ALTER TABLE `guiches`
  ADD PRIMARY KEY (`ID`);

--
-- Índices de tabela `senhas`
--
ALTER TABLE `senhas`
  ADD PRIMARY KEY (`ID`);

--
-- AUTO_INCREMENT para tabelas despejadas
--

--
-- AUTO_INCREMENT de tabela `guiches`
--
ALTER TABLE `guiches`
  MODIFY `ID` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=3;

--
-- AUTO_INCREMENT de tabela `senhas`
--
ALTER TABLE `senhas`
  MODIFY `ID` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=1;
ALTER TABLE `senhas`
  ADD INDEX `idx_senhas_guiche_stat` (`guiche_id`, `stat`),
  ADD INDEX `idx_senhas_fila` (`stat`, `prioridade`, `emissao`, `ID`),
  ADD CONSTRAINT `fk_senhas_guiche` FOREIGN KEY (`guiche_id`) REFERENCES `guiches` (`ID`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
