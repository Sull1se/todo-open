# Android 设计资源

此目录基于 design0 0.5.1 裁剪，供本项目的 design0 模块使用。保留 Compose 主题、语义令牌和 Lucide 矢量图标。排版使用系统无衬线、衬线和等宽字体，中文动态标题优先使用系统无衬线字体。应用字号仍跟随系统缩放。

以应用 Context 获取 d0Preferences() 单例存储的 Flow。用 collectAsState(initial = null) 或等价生命周期订阅读取首个偏好后呈现首个内容帧，读取期间保留启动背景。更改用 saveD0Preference，宿主处理写入失败并提示重试。各窗口订阅同一存储，系统配置由 isSystemInDarkTheme() 读取，手动选项优先。

```kotlin
Design0Theme(preference, script = D0Script.Latin) {
    D0DensityRegion(D0Density.Compact) {
        val tokens = LocalD0.current
        Text(title, style = tokens.textStyle(D0TextRole.PageTitle, dynamicTitle = true))
    }
}
```

按主要段落语言选 Latin 或 Cjk。使用 textStyle 获取文字样式。

## 平台行为

LocalD0 提供完整语义色、图标、字阶、运动、窗口与密度值。Material 角色由 materialColors、materialTypography、materialShapes 适配，控件需要特定文字或品牌前景时直接取语义角色。自适应窗格传实际可用宽度给 d0Window。Android 输入维持 48dp 命中区。胶囊使用 CircleShape，圆弧角使用 RoundedCornerShape 与 d0InnerRadius。系统 inset 和返回操作由宿主管理。

Surface 显式取所属表面色，tonalElevation、shadowElevation 均设 0.dp。主题提供者关闭自动 tonal 叠加。浮层使用 d0Shadow(shape, tokens.shadowLow / shadowHigh)，OLED 跳过阴影。Dialog 用 d0DialogProperties() 禁用窗口默认 dim 后在所有者内绘制一次 colorScrim。ModalBottomSheet 传该 scrimColor。浮层窗口须预留阴影外边距，原生模态维护跨窗口所有权。Icon 使用 d0IconPainter 并传对应语义 tint。矢量读取器仅在解析资源时把 colorControlNormal 设为不透明蒙版，避免宿主主题的占位透明度重复作用于语义色。线宽和 RTL autoMirrored 已写入 XML。

d0Tween 接受已解析的时长和缓动。系统 MotionDurationScale 只由 Compose 应用一次。减少动态效果的时长、位移、缩放和循环使用 Reduce 上下文，周期为零时宿主跳过循环。

## 普通中性控件的触点纹波（R1）

从控件自身的交互源读取 PressInteraction.Press 的局部坐标；键盘激活或缺少位置时以控件中心为起点。将展开区域裁在控件形状内，在内容下绘制当前表面的按下终色。画布上取 `LocalD0.current.colorStatePressedOnCanvas`。同一位置只绘制一层按下反馈，选中状态下也使用同一终色。展开使用 fast 与 standard，减少动态效果时立即覆盖整个形状。匹配的 Release 或 Cancel 清除反馈并恢复当前底色，焦点指示独立绘制。
