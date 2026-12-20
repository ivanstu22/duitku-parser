const $ = (id) => document.getElementById(id);
const providers = [
  ["DANA", "id.dana", "Pembayaran berhasil Rp75.000"],
  [
    "BCA mobile",
    "com.bca",
    "Pengeluaran sebesar IDR 1,250,000.00 di kategori Makanan.",
  ],
  [
    "myBCA",
    "com.bca.mybca.omni.android",
    "Pemasukan sebesar IDR 50.00 di kategori Transfer Rekening.",
  ],
  ["GoPay", "com.gojek.gopay", "Uang terkirim Rp8.000"],
  ["OVO", "ovo.id", "Top up berhasil Rp10.000"],
  ["ShopeePay", "com.shopeepay.id", "Transfer masuk Rp2.000 dari Contoh"],
  ["UOB", "com.uob.id.digitalbank", "Transfer masuk Rp25.000"],
  ["Flip", "id.flip", "Transfer berhasil Rp50.000 ke BCA"],
];
const notes = {
  EXPENSE:
    "An outgoing payment. Check for duplicate receipts before counting it.",
  INCOME:
    "An incoming transaction. Check the source before counting it as income.",
  TOP_UP: "A wallet top-up may be a transfer between your own accounts.",
  CARD_REPAYMENT: "Reconcile this repayment with your card account.",
  IGNORED: "This alert was filtered out. No amount should be recorded.",
  UNRESOLVED: "No single reliable amount was found. Review the alert manually.",
  UNKNOWN_STATUS: "The amount is visible, but completion is uncertain.",
  UNKNOWN_DIRECTION: "The amount is visible, but the direction is uncertain.",
  FLIP_RECEIPT:
    "Match this Flip receipt with its bank charge to avoid double counting.",
  DANA_CARD_RECEIPT:
    "Match this DANA receipt with its card charge before counting it.",
};
const provider = $("provider"),
  message = $("message");
const buttons = [...document.querySelectorAll("#samples button")];
const tabs = [...document.querySelectorAll(".tabs button")];
for (const [label, pkg] of providers) provider.add(new Option(label, pkg));
let worker,
  timeout,
  output,
  tab = 0;
function render() {
  $("copy").textContent = "Copy " + tabs[tab].textContent;
  $("copy").disabled = !output;
  $("code").textContent = output?.[tab] || "—";
  tabs.forEach((t, i) => t.setAttribute("aria-pressed", i === tab));
}
function clear(status, explanation = "") {
  clearTimeout(timeout);
  if (worker) worker.onmessage = null;
  $("count").textContent = message.value.length + " / 2048";
  $("status").textContent = status;
  $("amount").textContent = "—";
  $("explain").textContent = explanation;
  output = null;
  render();
}
function parse() {
  clear("Parsing…");
  if (!message.value.trim())
    return clear("Empty input", "Enter a fictional notification to parse.");
  const pkg = provider.value,
    text = message.value;
  worker?.terminate();
  worker = new Worker("worker.js");
  const fail = () => {
    worker.terminate();
    clear("Unable to parse", "Try a shorter example or reset the playground.");
  };
  worker.onerror = fail;
  timeout = setTimeout(fail, 6000);
  worker.onmessage = ({ data }) => {
    clearTimeout(timeout);
    const [kind, raw] = data.split(":");
    const amountIdr = Number(raw);
    $("status").textContent = kind;
    $("amount").textContent = amountIdr
      ? "Rp" + amountIdr.toLocaleString("id-ID")
      : "—";
    $("explain").textContent =
      notes[kind] || "Review this notification manually.";
    const literal = JSON.stringify(text).replace(
      /[\u0000-\u001f\u007f-\u009f]/g,
      (c) => "\\u" + c.charCodeAt(0).toString(16).padStart(4, "0"),
    );
    const call = 'NotificationParser.parse(\n    "' + pkg + '",\n    ';
    output = [
      JSON.stringify({ kind, amountIdr }, null, 2),
      "import id.duitku.lab.NotificationParser;\n\n// Inside a method\nNotificationParser.Result result = " +
        call +
        literal +
        "\n);",
      "import id.duitku.lab.NotificationParser\n\nval result = " +
        call +
        literal.replaceAll("$", "\\$") +
        "\n)",
    ];
    render();
  };
  worker.postMessage([pkg, text]);
}
function sample(i) {
  const [name, , example] = providers[provider.selectedIndex];
  buttons[0].textContent =
    {
      OVO: "Top-up",
      myBCA: "Income",
      ShopeePay: "Income",
      UOB: "Income",
      Flip: "Receipt",
      GoPay: "Transfer",
    }[name] || "Payment";
  message.value = [
    example,
    "Pembayaran pending Rp75.000",
    example + " Saldo Rp88.000",
  ][i];
  buttons.forEach((b, j) => b.setAttribute("aria-pressed", j === i));
  parse();
}
buttons.forEach((b, i) => (b.onclick = () => sample(i)));
tabs.forEach(
  (b, i) =>
    (b.onclick = () => {
      tab = i;
      render();
    }),
);
provider.onchange = () => sample(0);
message.oninput = () => {
  buttons.forEach((b) => b.setAttribute("aria-pressed", false));
  clear("Ready", "Select Parse notification to update the result.");
};
$("reset").onclick = () => {
  provider.selectedIndex = tab = 0;
  sample(0);
};
$("input").onsubmit = (e) => {
  e.preventDefault();
  parse();
  if (matchMedia("(max-width:760px)").matches)
    document.querySelector("article").scrollIntoView({ block: "nearest" });
};
$("copy").onclick = async () => {
  try {
    await navigator.clipboard.writeText($("code").textContent);
    $("copy").textContent = "Copied!";
  } catch {
    const range = document.createRange();
    range.selectNodeContents($("code"));
    getSelection().removeAllRanges();
    getSelection().addRange(range);
    $("copy").textContent = "Select & copy";
  }
};
sample(0);
