# Guia de Publicação — Google Play Console (`Simula Juros`)

## 1. Ficha da Loja (Português - Brasil)
- **Nome do app (máx. 30 caracteres):** `Simula Juros`
- **Descrição curta (máx. 80 caracteres):**
  `Simule juros compostos com taxa equivalente, gráfico e tabela mês a mês.`
- **Descrição completa:**
  Planeje seus objetivos financeiros com clareza usando o **Simula Juros**.

  A partir do valor inicial, aporte mensal, taxa de juros anual (%) e prazo em meses, o aplicativo calcula automaticamente a taxa mensal equivalente `(1 + i_anual)^(1/12) - 1` e projeta a evolução do seu patrimônio mês a mês.

  **Principais recursos:**
  • Conversão exata de taxa anual para taxa mensal equivalente
  • Gráfico interativo de evolução (toque ou arraste para inspecionar cada mês)
  • Tabela completa mês a mês com filtro de marcos anuais
  • Comparação lado a lado de até 4 cenários salvos localmente
  • Exportação rápida em CSV ou resumo formatado para compartilhar
  • Modo claro, escuro ou automático do sistema
  • 100% offline e privado: nenhum dado pessoal é coletado ou enviado a servidores

  *Aviso: Os resultados têm caráter exclusivamente educativo e matemático e não constituem recomendação de investimento.*

## 2. Arquivos Gráficos Gerados
- **Ícone 512×512 PNG:** `store_assets/play_store_icon_512.png`
- **Recurso Gráfico (Feature Graphic) 1024×500 PNG:** `store_assets/feature_graphic_1024x500.png`
- **Política de Privacidade HTML:** `store_assets/privacy_policy.html` (hospede este arquivo em GitHub Pages ou domínio próprio e informe a URL no Play Console).

## 3. Questionários do Google Play Console
- **Segurança dos dados (Data Safety):**
  - O app coleta ou compartilha algum dos tipos de dados obrigatórios do usuário? **Não** (app 100% offline, sem SDKs de analytics, anúncios ou rede).
- **Recursos financeiros (Financial Features Declaration):**
  - Marque que o aplicativo **não fornece** produtos/serviços financeiros, empréstimos, crédito ou investimentos reais — atua apenas como calculadora/simulador educacional.
- **Público-alvo:** Maiores de 13 anos / Público geral (Categoria: Finanças).

## 4. Geração do Android App Bundle (`.aab`) de Produção
No `app/build.gradle.kts`, `isMinifyEnabled = true` e `isShrinkResources = true` já estão ativados para `release`.
Para assinar o `.aab` fora do AI Studio:
1. Gere sua keystore de upload (`keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload`).
2. Defina `KEYSTORE_PATH`, `STORE_PASSWORD` e `KEY_PASSWORD` no ambiente ou gere pelo menu de exportação/APK/AAB do AI Studio.
3. Execute `./gradlew :app:bundleRelease` para gerar `app/build/outputs/bundle/release/app-release.aab`.
