# Guia de Publicação — Google Play Console (`Simula Juros`)

## 1. Ficha da Loja (Português - Brasil)
- **Nome do app (máx. 30 caracteres):** `Simula Juros`
- **Descrição curta (máx. 80 caracteres):**
  `Simule juros compostos com taxas do Banco Central, gráfico e tabela mensal.`
- **Descrição completa:**
  Planeje seus investimentos com clareza usando o **Simula Juros**.

  Consultando diretamente os indicadores oficiais do **Banco Central do Brasil (Selic, CDI, IPCA e Poupança)**, o aplicativo converte automaticamente a taxa anual para a taxa mensal equivalente `(1 + i_anual)^(1/12) - 1` e projeta a evolução do seu patrimônio mês a mês.

  **Principais recursos:**
  • Modalidades reais: CDB (% do CDI), LCI/LCA (isento de IR), Tesouro Selic, Poupança, Tesouro IPCA+ e Taxa Manual
  • Seleção por Mês/Ano inicial e final ou por quantidade de meses, com prévia em R$ enquanto você digita
  • Estimativa de IR regressivo por aporte, taxa opcional de custódia, ganho real acima do IPCA e renda passiva no vencimento
  • Simulação Reversa: calcule o aporte mensal para atingir uma Meta de Patrimônio ou Renda Passiva mensal acima da inflação
  • Gráfico interativo acessível (TalkBack) e tabela completa mês a mês com filtro anual
  • Comparação visual de até 4 cenários no mesmo gráfico, com alternância Bruto vs. Líquido (pós-IR)
  • Exportação real de arquivo `.csv` para Excel e Google Planilhas sem permissões extras
  • Modo claro, escuro ou automático do sistema, com cache local para uso offline

  *Aviso: As consultas ao Banco Central são apenas para leitura de indicadores públicos. Nenhum dado pessoal ou financeiro é coletado. Os resultados têm caráter educativo e matemático e não constituem recomendação de investimento.*

## 2. Arquivos Gráficos Gerados
- **Ícone 512×512 PNG:** `store_assets/play_store_icon_512.png`
- **Recurso Gráfico (Feature Graphic) 1024×500 PNG:** `store_assets/feature_graphic_1024x500.png`
- **Política de Privacidade HTML:** `store_assets/privacy_policy.html` (hospede este arquivo em GitHub Pages ou domínio próprio e informe a URL no Play Console).

## 3. Questionários do Google Play Console
- **Segurança dos dados (Data Safety):**
  - O app coleta ou compartilha dados pessoais do usuário? **Não** (app realiza apenas requisições GET públicas de leitura ao `api.bcb.gov.br`, sem envio de dados do usuário, sem analytics e sem anúncios).
- **Recursos financeiros (Financial Features Declaration):**
  - Marque que o aplicativo **não fornece** produtos/serviços financeiros, empréstimos, crédito ou investimentos reais — atua apenas como calculadora/simulador educacional.
- **Público-alvo:** Maiores de 13 anos / Público geral (Categoria: Finanças).

## 4. Geração do Android App Bundle (`.aab`) de Produção
No `app/build.gradle.kts`, `isMinifyEnabled = true` e `isShrinkResources = true` já estão ativados para `release`.
Para assinar o `.aab` fora do AI Studio:
1. Gere sua keystore de upload (`keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload`).
2. Defina `KEYSTORE_PATH`, `STORE_PASSWORD` e `KEY_PASSWORD` no ambiente ou gere pelo menu de exportação/APK/AAB do AI Studio.
3. Execute `./gradlew :app:bundleRelease` para gerar `app/build/outputs/bundle/release/app-release.aab`.
