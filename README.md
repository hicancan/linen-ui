# Linen UI

同一组视觉语义，三个原生实现。浏览器用 React，Android 用 Jetpack Compose，Windows 用 WinUI。三个[通讯录示例](#运行示例)都可以离线查找联系人，加入或移出常用列表，取消操作，切换明暗主题。

[视觉定义](tokens/values.json)集中管理颜色、字级、圆角、间距、焦点、动效和布局尺寸。控件负责语义、状态、键盘操作和绘制。调用者提供排序后的内容、可访问名称、当前选择和回调，自己管理数据和导航。可复用的选择、列表、输入和确认各自保留平台习惯。

折叠区由平台管理展开状态。Web 直接使用原生 `<details><summary>…</summary>…</details>`，加载样式后会自动显示细线箭头。需要由应用控制展开状态时，在按钮上使用 `class="linen-disclosure"` 和 `aria-expanded`。Android 使用 `Disclosure`，Windows 使用 `Kit.Disclosure`。展开时箭头转向下方，收起时指向行尾。嵌套折叠区互不影响，系统要求减少动效时立即切换。

## 怎样组合一张页面

页面的阅读顺序从标题与范围开始，接着是当前可做的事、同一范围下的视图和视图工具。窗口变窄时保留选择和键盘焦点，允许完整控件换行。应用传入展示内容及动作，决定哪个范围代表今天、哪个选项不可用，以及放弃编辑前是否需要确认。

| 通用界面 | React | Compose | WinUI |
| --- | --- | --- | --- |
| 标题与交互区域 | `PageHeader` | `PageHeader` | `PageHeader` |
| 页面范围或工具栏当前值 | `TextPicker` | `TextPicker` | `Kit.TextPicker` |
| 并列视图 | `Tabs` | `TextTabs` | `Kit.Tabs` |
| 逐页浏览 | `Pagination` | `Pagination` | `Kit.Pagination` |
| 同一列表即时筛选 | `TextFilter` | `TextFilter` | `Kit.TextFilter` |
| 可同时启用多项 | `ToggleGroup` | `MultiChoice` | `Kit.Pick` |
| 表单中的短互斥设置 | `Choice` | `Choice` | `Kit.Choice` |
| 可搜索的长列表 | `Picker`、`OptionList` | `SelectionField`、`PickerSearch` | `OptionList` |
| 带图标的菜单行 | `Row`、`LineIcon` | `KeyRow`、`LineIcon` | `Kit.ListRow`、`Kit.LineIcon` |
| 子页与返回 | `Sheet` | `PlainSheet` | `PanelHost` |
| 提示与重试 | `StatusView`、`Notice` | `EmptyState`、`ErrorNotice` | `StatusView` |

选择控件先看操作的结果。切换整页的范围时，标题旁只显示当前值和小箭头。展开后用勾标出选中项，与选项自身的备注分开。切换相邻视图用带下划线的页签。在原列表收窄结果用文字筛选，选中项加深、加粗。需要并排比较的设置用浅底单选，多选时每项独立开关。空间紧张或选项较多时，用当前值打开列表，必要时提供搜索。

键盘焦点和选择独立。文字菜单用回车、空格或上下键打开，方向键与 Home、End 移动焦点，回车选择，Esc 取消。触屏保留完整点击区域。放大字号时优先保留标题、选中值和操作，允许换行或横向滚动。

[图标几何](tokens/icons.json)只有一份。应用保存入口、名称及图标之间的关系，将图标作为行首的装饰传入。标题、说明、右侧的值和开关同属一个可点击区域，读屏只需停留一次。偏好开关、向下进入的操作和跳转地址使用各自原生的操作语义。

短列表的说明随选项保留，选择变化时它不会跟着移动。长列表允许搜索和试读，确认前不提交选择，禁用条件就近说明。窄屏从底部打开详情，桌面菜单可锚定在当前按钮旁。关闭子页恢复触发行，离开整组恢复最初的按钮。Web 的 `Sheet` 用 `menu` 标明页面、用行的 `action` 恢复焦点。编辑页省略 `menu`，在原生模态框内完成输入。应用在浮层中进入新地址时可调用 `replaceSheetRoute`，避免返回时经过空的过渡页。

### 窄列、短时段和工具栏

标题与范围同排时共用文字基线，摘要可独立换行。宽屏页头的两行工具共用右侧一列。导航切换与日常管理采用无框的轻量操作，确认、提交等主要动作保留强调色。只有明确指出交互后果的标签才适合单独显示。

固定高度的区域应先收起说明，再居中显示单行标题。放不下一行时仅保留标记。宿主始终提供完整的可访问名称与打开详情的操作。在时间轴上，两个相邻区间各自最多借用中间空白的一半，重叠区间保持原有层次。单列允许在空隙中调整位置。多列共用时间轴时，所有列使用相同的分隔线，短标签以原时段中点为中心等量向两侧扩展。实时指示线只参与绘制。

Web 用 `fitBands` 计算容纳区间，用 `BriefLabel` 展示短标签。Android 用 `TrackSpan` 和 `CompactLabel`，Windows 用 `FittedLabel`。区域坐标、字号和测量单位取自各端实际布局。

### 逐页浏览

应用按每页容量计算总页数，传入从 1 开始的当前页、总页数、导航名称、前后页名称和翻页回调。控件按容器宽度安排相邻页码，当前页和前后箭头保持在同一行。只有一页时整条收起。Web 的 `disabled` 可在读取期间禁用操作，收到结果后再更新页码。列表行使用 `Row` 的 `truncate` 时，标题和说明各占至多一行。

```tsx
<Pagination label="结果分页" previousLabel="上一页" nextLabel="下一页"
  page={page} pageCount={pageCount} onPage={openPage} />
```

## 安装同一版

[0.4.0 的发行文件](https://github.com/hicancan/linen-ui/releases/tag/v0.4.0)有三种。可以只取需要的一种。三个客户端放在同一代码库时，也可只锁定一次 npm 压缩包，它含前端模块、Kotlin 源文件和 Windows 构建资源。两种接法任选其一，避免重复编入。

### Web

使用 React 19 和 React DOM 19。以下命令从发行页安装，提交更新的锁文件。

```sh
npm install https://github.com/hicancan/linen-ui/releases/download/v0.4.0/hicancan-linen-ui-0.4.0.tgz
```

```tsx
import { Heading, Tabs } from '@hicancan/linen-ui';
import '@hicancan/linen-ui/style.css';

const items = [{ key: 'all', label: '全部' }, { key: 'saved', label: '常用' }];
export function Directory({ view, pick }: { view: string; pick: (key: string) => void }) {
  return <>
    <Heading title="通讯录" detail="编辑工作室" />
    <Tabs label="联系人范围" items={items} selected={view} onSelect={pick} />
  </>;
}
```

使用客户端路由时，在注册路由前调用一次 `installSurfaceNavigation()`。弹层会优先处理本页内的返回，收起后保留页面状态。没有弹层时，返回由页面正常处理。原生 `<dialog class="linen-panel">` 表单可调用 `presentDialog(dialog)`，照常使用 `method="dialog"` 和 `returnValue`。空间有限的视图可以给 `PageHeader` 传入 `compact`，允许副标题与标题同行，宽度不足时自动换行。

样式使用低优先级的默认值。可在容器上设置 `data-theme="light"` 或 `data-theme="dark"`，也可以跟随系统。要替换品牌色，给容器指定 `--brand` 和能在其上清晰阅读的 `--on-brand`。构建时可使用 `@hicancan/linen-ui/theme` 的 `theme(overlay)`、`dimensions` 与 `properties` 派生产品主题。

带图标或操作的输入框用 `InputGroup` 包住一个 `Input` 或 `Textarea`。可访问名称、值、事件和引用都留在输入控件上。点图标或留白即可输入，按 Tab 进入末尾的按钮后，焦点框跟着移到按钮上。

```tsx
<InputGroup>
  <LineIcon name="Plus" />
  <Input aria-label="新事项" value={text} onChange={event => setText(event.target.value)} />
  <Button variant="quiet" onClick={add}>添加</Button>
</InputGroup>
```

整个输入框就是表单时，使用 `<InputGroup as="form" onSubmit={submit}>`。若需把多行输入框与标注层叠放，给它们共用的那层容器加 `linen-input-slot`，高度由内容和布局决定。只有这个输入控件聚焦时，外壳才会显示一圈焦点线。表单里其他菜单和按钮保留自己的焦点。原生 HTML 可用外壳类 `linen-input-group` 和输入控件类 `linen-input` 复用这套样式。

### Android

示例使用 JDK 21、Android SDK 37.0 和 Compose，最低 API 26。将 `linen-ui-0.4.0.aar` 放入应用模块的 `libs/`。直接使用 AAR 时需显式引入依赖。

```kotlin
dependencies {
    implementation(files("libs/linen-ui-0.4.0.aar"))
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
}
```

```kotlin
import androidx.compose.runtime.Composable
import dev.linen.ui.*

@Composable
fun Directory(scope: String, pick: (String) -> Unit) {
    LinenTheme {
        TextTabs(listOf("all" to "全部", "saved" to "常用"), scope, onSelect = pick)
    }
}
```

从 `LightColors` 或 `DarkColors` 用 `copy` 调整颜色，将结果传给 `LinenTheme`。如果使用 npm 压缩包，改为将包内 `android/ui/src/main/kotlin` 和 `dist/android` 加入应用 Kotlin 源集，保留 Compose 依赖。

### Windows

使用启用了 WinUI 的 .NET 10 项目。将 `Linen.UI.0.4.0.nupkg` 放入本地 NuGet 源，在项目文件中添加 `<PackageReference Include="Linen.UI" Version="0.4.0" />`。包中的源文件、主题和 XAML 由应用一起编译。若使用 npm 压缩包，改为导入其中的 `windows/Linen.UI.props`。

在 [App.xaml](windows/example/App.xaml) 里将 `ms-appx:///Linen/Controls.xaml` 合并到 `XamlControlsResources` 之后。创建视图之前构建资源字典。

```cs
using Linen.UI;

// App.OnLaunched
Resources.MergedDictionaries.Add(LinenTheme.Build());
var tabs = Kit.Tabs([("all", "全部"), ("saved", "常用")], "all", key => Show(key));
```

先调用 `Paint.Configure` 可注入自有的深浅色映射。运行时用 `Paint.Turn` 和应用的 `RequestedTheme` 一起切换，已有画刷就地更新。

## 运行示例

从仓库根目录先运行 `npm ci` 与 `npm run tokens`。准备依赖和编译时需要联网，运行示例时无需网络或账号。

| 示例 | 构建与体验 |
| --- | --- |
| [Web](web/example/main.tsx) | Node 24，`npm test`，`npm run verify`。默认用 Edge，指定 `LINEN_BROWSER=chrome` 可改为 Chrome。生成的 `dist/example/index.html` 可直接打开 |
| [Android](android/example/src/main/kotlin/dev/linen/example/Contacts.kt) | 在 `android/` 执行 `./gradlew :ui:assembleRelease :example:installDebug`，连接测试机后执行 `./gradlew :example:connectedDebugAndroidTest` |
| [Windows](windows/example/App.xaml.cs) | 在 Windows 执行 `dotnet build windows/example/Contacts.csproj -c Release -p:Platform=x64 -r win-x64`，运行输出目录的 `Linen.Example.exe`。打包用 `dotnet pack windows/Linen.UI.csproj -p:PackageVersion=0.4.0` |

用方向键在「全部」和「常用」间切换，确认焦点跟随选中项。搜索「林」，取消加入后列表应保持原样。再确认加入并切到「常用」，新联系人应在结果里。输入无匹配的名字，再清空输入，检查空状态、焦点和原有选择。窄窗口、大字号和深色下重复一次。

## 许可

[AGPL-3.0-or-later](LICENSE)
