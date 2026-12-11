# SimulaJurosShared (Kotlin Multiplatform)

Módulo compartilhado (`:shared`) contendo **100% da matemática financeira, validação de formulário, formatação pt-BR e parsing da API SGS do Banco Central**, pronto para reutilização em Android e em um aplicativo **SwiftUI (iOS)**.

## Conteúdo do `commonMain`

- `CompoundInterestEngine`: simulação mensal composta, tabela regressiva de IR por aporte, taxa de custódia/administração, cálculo reverso de meta de patrimônio e renda passiva real acima do IPCA, resumo compartilhável e exportação CSV.
- `FinancialModels`: `InvestmentType`, `YearMonthValue`, `SimulationInput`, `MonthlyBreakdown`, `SimulationResult` e `SimulationPreset`.
- `SimulationFormValidator`: validação e sincronização entre intervalo Mês/Ano e quantidade de meses.
- `BrazilianFormatters`: formatação e parsing pt-BR puros em Kotlin (`currency`, `compactCurrency`, `percent1/2/4`, `parseDecimalInput`) sem dependência de `java.text` ou `Calendar`.
- `BcbRatesModels`: `BcbSgsConfig` (códigos das séries `432`, `4389`, `195`, `433` e URLs), `BcbSgsEntry`, `BcbRatesSnapshot` e `BcbRatesParser` (parser JSON puro + composição do IPCA em 12 meses).
- `CurrentDateProvider` (`expect`/`actual`): `Calendar` na JVM/Android e `Foundation.NSCalendar` no iOS.

## Gerando o XCFramework no macOS

```bash
./gradlew :shared:assembleSimulaJurosSharedReleaseXCFramework -PenableIosTargets=true
```

Saída gerada em:

```text
shared/build/XCFrameworks/release/SimulaJurosShared.xcframework
```

> Os targets Apple ficam atrás da propriedade `-PenableIosTargets=true` para manter builds Linux/CI Android rápidos e compatíveis com ambientes sem Xcode.

## Exemplo de uso no SwiftUI (iOS)

```swift
import SimulaJurosShared
import Foundation

func fetchBcbSnapshot() async throws -> BcbRatesSnapshot {
    func fetchSeries(_ code: Int32, _ count: Int32) async -> [BcbSgsEntry]? {
        let urlString = BcbSgsConfig.shared.seriesUrl(
            seriesCode: code,
            count: count,
            baseUrl: BcbSgsConfig.shared.BASE_URL
        )
        guard let url = URL(string: urlString),
              let (data, _) = try? await URLSession.shared.data(from: url),
              let json = String(data: data, encoding: .utf8) else {
            return nil
        }
        return BcbRatesParser.shared.parseSeriesJson(rawJson: json)
    }

    async let selic = fetchSeries(BcbSgsConfig.shared.SERIES_SELIC_META, 1)
    async let cdi = fetchSeries(BcbSgsConfig.shared.SERIES_CDI_ANUAL, 1)
    async let poupanca = fetchSeries(BcbSgsConfig.shared.SERIES_POUPANCA_NOVA, 1)
    async let ipca = fetchSeries(BcbSgsConfig.shared.SERIES_IPCA_MENSAL, 12)

    return try BcbRatesParser.shared.buildSnapshot(
        selicList: await selic,
        cdiList: await cdi,
        poupancaList: await poupanca,
        ipcaList: await ipca,
        fetchedAtMillis: Int64(Date().timeIntervalSince1970 * 1000)
    )
}
```
