# DuitKu Parser

[![Parser tests](https://github.com/ivanstu22/duitku-parser/actions/workflows/parser.yml/badge.svg)](https://github.com/ivanstu22/duitku-parser/actions/workflows/parser.yml)
[![Release](https://img.shields.io/github/v/release/ivanstu22/duitku-parser)](https://github.com/ivanstu22/duitku-parser/releases/latest)
![Java 8+](https://img.shields.io/badge/Java-8%2B-007c69)
[![MIT](https://img.shields.io/badge/license-MIT-007c69)](LICENSE)

Turn an Indonesian payment notification into a transaction kind and an amount in rupiah. The Java library runs offline with no external dependencies or Android SDK. Extracted from [DuitKu](https://github.com/ivanstu22/DuitKu).

**[Try the playground](https://duitku-parser.pages.dev/)** · [Install with Gradle](#install-with-gradle) · [Download JAR](https://github.com/ivanstu22/duitku-parser/releases/latest) · [Supported formats](#input)

## Try three DANA alerts

The same number appears in each message. Only the first one is a candidate expense.

| Fictional notification from `id.dana` | `kind()` | `amountIdr()` |
| --- | --- | ---: |
| Pembayaran berhasil Rp75.000 | `EXPENSE` | 75000 |
| Pembayaran pending Rp75.000 | `IGNORED` | 0 |
| Pembayaran berhasil Rp75.000 Saldo Rp88.000 | `UNRESOLVED` | 0 |

```mermaid
flowchart LR
    A[Package name + text] --> B[NotificationParser.parse]
    B --> C[Kind + amountIdr]
    C --> D[Your app reviews and reconciles]
```

### Kotlin

```kotlin
import id.duitku.lab.NotificationParser

fun example() {
    val result = NotificationParser.parse("id.dana", "Pembayaran berhasil Rp75.000")
    println(result.kind())      // EXPENSE
    println(result.amountIdr()) // 75000
}
```

### Java

```java
import id.duitku.lab.NotificationParser;

class Example {
    public static void main(String[] args) {
        NotificationParser.Result result =
            NotificationParser.parse("id.dana", "Pembayaran berhasil Rp75.000");
        System.out.println(result.kind() + " " + result.amountIdr());
    }
}
```

[The browser demo](playground/README.md) compiles the Java sources on main with TeaVM. It processes examples locally and can differ from a tagged release. Use fictional data only.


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

Found a format we missed? [Open an issue](https://github.com/ivanstu22/duitku-parser/issues/new) in English or Bahasa Indonesia. Include the provider, an invented message and your expected kind and amount. Never post a real notification, screenshot, account number or verification code.

Add a synthetic case to [ParserTest.java](test/ParserTest.java) and a similar case that must be ignored or reviewed. Keep any changes in the shared rules under [src/main/java](src/main/java/id/duitku/lab/). Rebuild the JAR before testing.

Released under the [MIT License](LICENSE).
