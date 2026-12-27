# dex2jar 2.4 NewTransformer patch (2.8.5 launch-crash fix)

`thirdparty.jar` is produced from the original `classes.dex` with dex2jar 2.4. Its IR pass
`com.googlecode.dex2jar.ir.ts.NewTransformer` has a bug on constructor calls shortened by R8:

* R8 turns `new-instance X; invoke-direct {v}, X.<init>` into
  `new-instance X; invoke-direct {v}, O.<init>` when `X`'s constructor is trivial (`O` is a
  superclass, usually `java/lang/Object`).
* `NewTransformer` merges the two statements into an `INVOKE_NEW` whose owner is taken from the
  `<init>` call (`O`) instead of the `new-instance` type (`X`), so the emitted JVM bytecode does
  `new java/lang/Object()` (or `new O()`) — wrong type.

In the 2.8.4 APK this produced 698 wrong `NEW` sites and **1,458 ART verification errors**
(`dex2oat64 --compiler-filter=verify`), including `K2.b()` which runs from
`androidx.startup.InitializationProvider.onCreate()` before the UI starts → `VerifyError` crash
on launch.

`PatchNewTransformer.java` (ASM tree API) rewrites the two `Exprs.nInvokeNew` call sites in
`replaceAST` / `replace0` so the owner is `NewExpr.type` (the real `new-instance` class), and makes
`NewTransformer$TObject.init` public (old class-file version, no nest-mates). After patching, the
rebuilt jar's `NEW` instructions match the original DEX `new-instance` types exactly and the
rebuilt APK passes ART verification with 0 errors.

Usage (done automatically by `~/mecha-reverse/tools/build_thirdparty_jar.sh`):

```sh
tools/dex2jar_patch/make_patch.sh <dex2jar/lib> <out-dir>
# then run Dex2jarCmd with <out-dir> prepended to -classpath
```
