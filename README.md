# Simula Juros

![Simula Juros](store_assets/feature_graphic_1024x500.png)

Aplicativo Android para simular o crescimento de investimentos com **juros compostos**, aportes mensais, modalidades reais do mercado brasileiro e taxas oficiais consultadas diretamente no **Banco Central do Brasil (SGS)**.

O projeto foi desenvolvido em Kotlin com Jetpack Compose e permite comparar cenários lado a lado (com gráfico comparativo), acompanhar a evolução mês a mês, calcular aportes para metas e exportar relatórios em texto ou arquivo `.csv`.

## Funcionalidades

- Integração direta com a API pública do Banco Central (`api.bcb.gov.br`): **Selic Meta (432)**, **CDI anualizado (4389)**, **Poupança (195)** e **IPCA 12 meses (433)**, com cache local offline
- Modalidades pré-configuradas: **CDB (% CDI)**, **LCI / LCA (isento de IR)**, **Tesouro Selic**, **Poupança**, **Tesouro IPCA+** e **Taxa Manual**
- Seleção de período por **Mês/Ano inicial e final** ou por **quantidade de meses**
- Conversão exata da taxa anual para a taxa mensal equivalente `(1 + taxa_anual)^(1/12) - 1`
- Estimativa de **IR regressivo por aporte**, taxa opcional de custódia/administração e ganho real acima do IPCA
- Calculadora reversa de **aporte mensal necessário para meta**
- Gráfico interativo da evolução patrimonial com suporte a leitor de tela (TalkBack)
- Cronograma completo mês a mês com filtro para marcos anuais
- Comparação de até quatro cenários salvos com gráfico de curvas sobrepostas
- Exportação de resumo em texto e arquivo `.csv` real via `FileProvider`
- Temas claro, escuro e automático persistidos com Jetpack DataStore
- Interface responsiva para celulares e tablets (`NavigationBar` / `NavigationRail`)

## Como funciona

A taxa mensal equivalente é calculada a partir da taxa anual efetiva:

```text
taxa_mensal = (1 + taxa_anual)^(1/12) - 1
```

Para cada mês, o saldo recebe os juros do período e o aporte mensal:

```text
juros_mensais = saldo * taxa_mensal
saldo = saldo + juros_mensais + aporte_mensal
```

Os cálculos e estimativas de IR regressivo por aporte ocorrem localmente no dispositivo e têm caráter educacional.

## Tecnologias

- Kotlin Multiplatform (`:shared`) para regra financeira, validação, formatação pt-BR e parser da API do Banco Central (Android JVM + iOS XCFramework)
- Kotlin & Coroutines (`supervisorScope` para resiliência da API)
- Jetpack Compose & Material 3
- Retrofit, OkHttp e Moshi (adapters gerados via KSP, sem reflection)
- AndroidX Lifecycle e ViewModel
- Jetpack DataStore Preferences & FileProvider
- JUnit, `kotlin.test` e Robolectric
- GitHub Actions CI/CD com Testes, Android Lint, Detekt, verificação R8/assinatura e XCFramework iOS

## Requisitos

- Android Studio com suporte a Jetpack Compose
- JDK 17 ou superior
- Android SDK 36
- Dispositivo ou emulador com Android 7.0 (API 24) ou superior

## Executando o projeto

Clone o repositório e abra a pasta no Android Studio:

```bash
git clone https://github.com/FranciscoDias87/calculadora_JurosCompostos.git
cd calculadora_JurosCompostos
```

Execute o app por meio do botão **Run** no Android Studio ou pelo terminal:

```bash
./gradlew :app:assembleDebug
```

O APK será gerado em:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Testes e Qualidade

Execute os testes do núcleo compartilhado KMP e os testes Android/Robolectric com:

```bash
./gradlew :shared:jvmTest :app:testDebugUnitTest :app:lintDebug
```

## Estrutura

```text
├── shared/src/
│   ├── commonMain/kotlin/com/simulajuros/shared/  # Motor financeiro, modelos, validador, formatadores e parser BCB
│   ├── jvmMain/                                   # Provedor de data JVM/Android
│   ├── iosMain/                                   # Provedor de data Apple (NSCalendar) para SwiftUI
│   └── commonTest/                                # Testes multiplataforma
├── app/src/main/java/com/example/
│   ├── data/       # API SGS do Banco Central (Retrofit/Moshi) e persistência DataStore
│   ├── domain/     # Caso de uso de sincronização BCB
│   ├── ui/         # Simulador, cronograma, comparação, gráficos e tema Material 3
│   └── MainActivity.kt
├── config/detekt/detekt.yml
└── .github/workflows/android-ci.yml
```

## Build de produção e CI/CD

A configuração de release utiliza minificação R8 e remoção de recursos não utilizados:

```bash
./gradlew :app:bundleRelease
```

O Android App Bundle será gerado em:

```text
app/build/outputs/bundle/release/app-release.aab
```

A assinatura exige as variáveis `KEYSTORE_PATH`, `STORE_PASSWORD` e `KEY_PASSWORD` (no GitHub Actions, configure os secrets `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_STORE_PASSWORD` e `UPLOAD_KEY_PASSWORD`). Para gerar o `SimulaJurosShared.xcframework` para iOS/SwiftUI em macOS, consulte `shared/README.md`.

## Privacidade

O aplicativo consulta apenas séries econômicas públicas da API do Banco Central do Brasil (`api.bcb.gov.br`), sem enviar dados pessoais ou financeiros para servidores. As entradas da simulação, cenários fixados, cache das taxas e preferências de tema são armazenados localmente no dispositivo.

## Aviso

Este projeto é uma ferramenta matemática e educacional. Os resultados e estimativas de IR não constituem recomendação de investimento.
