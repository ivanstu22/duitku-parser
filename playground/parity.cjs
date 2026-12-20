// Use the synthetic Java suite as the sole source of fixtures.
const { execFileSync } = require("node:child_process");
const { parseNotification } = require("./build/site/engine.js");
const { resolve } = require("node:path");

const fixtures = execFileSync(
  "java",
  [
    "-Dduitku.parity=true",
    "-cp",
    resolve(__dirname, "../build/classes/java/main"),
    resolve(__dirname, "../test/ParserTest.java"),
  ],
  { encoding: "utf8" },
)
  .trim()
  .split(/\r?\n/);
const summary = fixtures.pop();
if (!fixtures.length || !summary.startsWith(fixtures.length + " "))
  throw Error("Missing Java cases");
const decode = (value) =>
  value === "-" ? null : Buffer.from(value, "base64").toString();
fixtures.forEach((line, i) => {
  const [pkg, text, expected] = line.split("|");
  const actual = parseNotification(decode(pkg), decode(text));
  if (actual !== expected) throw Error("Engine mismatch at case " + (i + 1));
});
console.log(fixtures.length + " JVM and TeaVM cases matched");
