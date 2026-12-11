# Simula Juros

![Simula Juros](store_assets/feature_graphic_1024x500.png)

Aplicativo Android para simular o crescimento de investimentos com **juros compostos** e aportes mensais.

O projeto foi desenvolvido em Kotlin com Jetpack Compose e permite comparar cenários, acompanhar a evolução mês a mês e exportar os resultados.

## Funcionalidades

- Simulação com capital inicial, aporte mensal, taxa anual e prazo em meses
- Conversão da taxa anual para a taxa mensal equivalente
- Gráfico interativo da evolução do patrimônio
- Cronograma completo mês a mês
- Filtro para visualizar somente marcos anuais
- Comparação de até quatro cenários salvos
- Exportação de resumo em texto e da tabela em CSV
- Temas claro, escuro e automático
- Persistência local com Jetpack DataStore
- Interface responsiva para celulares e tablets
- Operação 100% offline

## Como funciona

A taxa mensal equivalente é calculada a partir da taxa anual informada:

```text
taxa_mensal = (1 + taxa_anual)^(1/12) - 1
```

Para cada mês, o saldo recebe os juros do período e o aporte mensal:

```text
juros_mensais = saldo * taxa_mensal
saldo = saldo + juros_mensais + aporte_mensal
```

Os resultados são calculados localmente no dispositivo e têm caráter educacional.

## Tecnologias

- Kotlin
- Jetpack Compose
- Material 3
- AndroidX Lifecycle e ViewModel
- Jetpack DataStore Preferences
- Kotlin Coroutines
- JUnit e Robolectric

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

## Testes

Execute os testes unitários com:

```bash
./gradlew test
```

Os testes cobrem o cálculo de juros compostos, a taxa mensal equivalente, o tratamento da taxa zero e a leitura de valores no formato brasileiro.

## Estrutura

```text
app/src/main/java/com/example/
├── data/       # Persistência com DataStore
├── domain/     # Motor de cálculo e formatadores
├── ui/
│   ├── components/ # Gráfico e componentes visuais
│   ├── screens/    # Simulador, cronograma e comparação
│   └── theme/      # Tema Material 3
└── MainActivity.kt
```

## Build de produção

A configuração de release já utiliza minificação e remoção de recursos não utilizados:

```bash
./gradlew :app:bundleRelease
```

O Android App Bundle será gerado em:

```text
app/build/outputs/bundle/release/app-release.aab
```

A assinatura exige as variáveis `KEYSTORE_PATH`, `STORE_PASSWORD` e `KEY_PASSWORD`. Consulte `app/build.gradle.kts` para a configuração completa.

## Privacidade

O aplicativo não envia dados pessoais para servidores. As entradas da simulação, cenários fixados e preferências de tema são armazenados localmente no dispositivo.

## Aviso

Este projeto é uma ferramenta matemática e educacional. Os resultados não consideram impostos, inflação, custos, volatilidade ou outras condições reais e não constituem recomendação de investimento.
