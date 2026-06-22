# libjpeg-turbo 预编译产物（arm64-v8a）

由 `app/scripts/build_libjpeg_turbo_arm64.sh` 生成。Android 工程实际只依赖：

```
arm64-v8a/
  include/          # 头文件（turbojpeg.h 等）
  lib/libturbojpeg.a # 静态库
```

`bin/`、`share/`、`pkgconfig/`、`cmake/` 等为桌面端完整安装包内容，已精简移除。
许可证见上级目录 `LICENSE.md`。
