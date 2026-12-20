# DuitKu Parser

Read a single Indonesian bank or wallet notification as a transaction kind and a whole-rupiah amount. This Java library runs offline. It has no external dependencies and needs no Android SDK. Extracted from [DuitKu](https://github.com/ivanstu22/DuitKu) and distributed under the MIT License.

## Install with Gradle

Add JitPack to the repositories in `settings.gradle.kts`. Limit the repository to this module.

```kotlin
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven {
            url = uri("https://jitpack.io")
            content { includeModule("com.github.ivanstu22", "duitku-parser") }
        }
    }
}
```

In your module's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("com.github.ivanstu22:duitku-parser:v0.1.0")
}
```

For manual installation, use the binary JAR from [GitHub Releases](https://github.com/ivanstu22/duitku-parser/releases/tag/v0.1.0). The sources JAR is for browsing in your IDE.

## Build and try it

With JDK 17 installed, run `./gradlew clean build` (Windows: `.\gradlew.bat clean build`). This runs the parser checks and writes the binary and sources JARs to `build/libs/`.

### Without Gradle

Run from this directory with JDK 17 on your PATH. The library targets Java 8 bytecode.

```sh
javac "@sources.args"
jar --create --file build/duitku-parser.jar -C build/classes . LICENSE
java -cp build/duitku-parser.jar test/ParserTest.java
java -cp build/duitku-parser.jar examples/Example.java
```

The example prints `EXPENSE 12345`. The tests use fictional inputs. To consume the JAR, add it to your classpath or copy it into your module's `libs/` directory and add `implementation(files("libs/duitku-parser.jar"))` to your Gradle dependencies.

```java
import id.duitku.lab.NotificationParser;

// Inside your method
NotificationParser.Result result = NotificationParser.parse(
    "id.dana", "Pembayaran berhasil Rp12.345");
if (result.kind() == NotificationParser.Kind.EXPENSE) {
    long rupiah = result.amountIdr();
}
```

## Input

Pass the originating Android package name and one combined title/body string. Use the package from the OS. The parser cannot authenticate the sender or verify settlement. Treat every result as a suggestion. Never log real notifications or include them in bug reports.

| Source | Package name |
| --- | --- |
| BCA mobile | `com.bca` |
| myBCA | `com.bca.mybca.omni.android` |
| UOB | `com.uob.id.digitalbank` |
| GoPay | `com.gojek.gopay` |
| DANA | `id.dana` |
| OVO | `ovo.id` |
| ShopeePay | `com.shopeepay.id` |
| Flip | `id.flip` |

Coverage depends on wording. Grab requires locally paired card information and Gmail previews require separate consent and routing. Both are outside this API. The library does not read notifications, store records, reconcile copies across providers or compute balances.

## Interpret results

`parse` returns an immutable result. The result holds only a kind and a number. A zero amount means no reliable amount is available.

| Kind | Meaning |
| --- | --- |
| `INCOME`, `EXPENSE` | Candidate incoming or outgoing transaction. Check for duplicates before updating totals. |
| `TOP_UP`, `CARD_REPAYMENT` | Possible movement between accounts. Reconcile separately. |
| `DANA_CARD_RECEIPT`, `FLIP_RECEIPT` | Supporting receipt. Match it to the bank charge before counting it. |
| `UNKNOWN_DIRECTION`, `UNKNOWN_STATUS` | Amount recognized. Direction or completion needs review. |
| `UNRESOLVED` | No usable transaction could be extracted, for example when both a payment and a balance appear. |
| `IGNORED` | Filtered input such as reminders, failed payments or OTPs. Also returned for null, blank or oversized text (over 2,048 UTF-16 units). |
| `UNSUPPORTED` | Missing or unsupported package. |

## Contribute

Add a synthetic case to [ParserTest.java](test/ParserTest.java) and a similar case that must be ignored or reviewed. Keep any changes in the shared rules under [src/main/java](src/main/java/id/duitku/lab/). Rebuild the JAR before testing.

Released under the [MIT License](LICENSE).
