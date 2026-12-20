# Browser playground

[Open the live playground](https://duitku-parser.pages.dev/). This separate build uses TeaVM to compile the same Java sources as the library. Only this web build needs TeaVM. A local worker runs the parser and returns a kind and an amount. The text stays in the browser. Use fictional examples.

From the repository root, with JDK 17, Node.js and Python available, run

```sh
./gradlew build
./gradlew -p playground site
node playground/parity.cjs
python -m http.server 8177 --bind 127.0.0.1 --directory playground/build/site
```

Open http://127.0.0.1:8177. On Windows use `.\gradlew.bat`. Deploy only `playground/build/site` to static hosting with support for the included Cloudflare Pages headers.

The web bridge trims boundary whitespace after checking the original length to avoid deep recursion in the browser regex engine. The parity test replays synthetic JVM cases against the compiled JS. These checks cover the fixtures, not every possible input. The demo follows main and may differ from a tagged release.

The browser bundle includes the TeaVM runtime. See [license](public/TEAVM-LICENSE.txt) and [notices](public/TEAVM-NOTICE.txt).
