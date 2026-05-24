# 模拟位置应用 (Mock Location App)

## 功能说明

这是一个Android模拟位置应用，可以使用开发者模式的模拟位置功能来模拟GPS定位，让其他应用读取到模拟的位置信息。

### 主要功能
- 输入经度、纬度、海拔来设置模拟位置
- 一键开启/关闭模拟位置
- 预设常用位置（北京、上海、广州、深圳）
- 后台服务持续更新位置

## 使用方法

### 1. 开启开发者选项
1. 打开手机设置
2. 找到"关于手机"
3. 连续点击"版本号"7次，开启开发者模式

### 2. 设置模拟位置应用
1. 进入"开发者选项"
2. 找到"选择模拟位置信息应用"
3. 选择"模拟位置"应用

### 3. 使用应用
1. 打开应用
2. 输入目标位置的经度、纬度、海拔
3. 或使用预设位置按钮快速设置
4. 点击"开启模拟位置"按钮
5. 其他应用将会读取到模拟的位置

## 注意事项

- 需要Android 6.0 (API 24) 或更高版本
- 需要开启位置权限
- 需要在开发者选项中设置此应用为模拟位置应用
- 部分应用可能会检测模拟位置并拒绝使用

## 技术实现

- 使用 `LocationManager.addTestProvider()` 添加测试位置提供者
- 使用 `LocationManager.setTestProviderLocation()` 设置模拟位置
- 使用前台服务持续更新位置
- 支持GPS和网络位置提供者

## 构建说明

### 环境要求
- Android Studio Hedgehog (2023.1.1) 或更高版本
- JDK 17 或更高版本
- Android SDK 34

### 构建步骤
1. 使用 Android Studio 打开项目
2. 等待 Gradle 同步完成
3. 点击 "Build" -> "Build Bundle(s) / APK(s)" -> "Build APK(s)"
4. APK 文件将生成在 `app/build/outputs/apk/debug/` 目录

### 命令行构建
```bash
./gradlew assembleDebug
```

## 文件结构

```
MockLocationNative/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/mocklocation/
│   │   │   ├── MainActivity.java      # 主界面
│   │   │   └── MockLocationService.java # 模拟位置服务
│   │   ├── res/
│   │   │   ├── layout/
│   │   │   │   └── activity_main.xml  # 主界面布局
│   │   │   ├── drawable/
│   │   │   │   └── *.xml              # 图形资源
│   │   │   └── values/
│   │   │       ├── strings.xml        # 字符串资源
│   │   │       └── colors.xml         # 颜色资源
│   │   └── AndroidManifest.xml        # 应用配置
│   └── build.gradle                   # 模块构建配置
├── build.gradle                       # 项目构建配置
├── settings.gradle                    # 项目设置
└── gradle/wrapper/                    # Gradle包装器
```

## 许可证

Apache License 2.0
