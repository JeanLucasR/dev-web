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
('C', 1),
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
  `prioritarias_consecutivas` int(11) NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Despejando dados para a tabela `guiches`
--

INSERT INTO `guiches` (`ID`, `atende_cnh`, `atende_emissao`, `atende_lic`, `abertura`, `prioritarias_consecutivas`) VALUES
(1, NULL, NULL, NULL, NULL, 0),
(2, NULL, NULL, NULL, NULL, 0);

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
  `guiche_id` int(11) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Despejando dados para a tabela `senhas`
--

INSERT INTO `senhas` (`ID`, `codigo`, `prioridade`, `tipo`, `stat`, `emissao`, `chamada`, `inicio_atendimento`, `termino_atendimento`, `guiche_id`) VALUES
(1, 'E0000', 0, 'E', 'AGUARDANDO', '2026-12-01 12:00:00', NULL, NULL, NULL, NULL),
(2, 'E0001', 0, 'E', 'AGUARDANDO', '2026-12-01 12:00:00', NULL, NULL, NULL, NULL),
(3, 'EP0002', 1, 'E', 'AGUARDANDO', '2026-12-01 12:00:00', NULL, NULL, NULL, NULL),
(4, 'C0003', 0, 'C', 'AGUARDANDO', '2026-12-01 12:00:00', NULL, NULL, NULL, NULL),
(5, 'LIC0004', 0, 'LIC', 'AGUARDANDO', '2026-12-01 12:00:00', NULL, NULL, NULL, NULL);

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
  ADD PRIMARY KEY (`ID`),
  ADD KEY `idx_senhas_guiche_stat` (`guiche_id`,`stat`),
  ADD KEY `idx_senhas_fila` (`stat`,`prioridade`,`emissao`,`ID`);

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
  MODIFY `ID` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=16;

--
-- Restrições para tabelas despejadas
--

--
-- Restrições para tabelas `senhas`
--
ALTER TABLE `senhas`
  ADD CONSTRAINT `fk_senhas_guiche` FOREIGN KEY (`guiche_id`) REFERENCES `guiches` (`ID`);
COMMIT;
