// The script engine in the server knows the language, not a browser: the few things the rules'
// libraries expect to exist.
for (const name of ["Blob", "FormData", "Headers", "Request", "Response", "URL", "File"]) {
  globalThis[name] ??= function () {};
}
globalThis.process ??= { env: { NODE_ENV: "production" } };
