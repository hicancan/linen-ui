using Linen.UI;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Windows.Graphics;

namespace Linen.Example;

public partial class App : Application
{
    private Window? window;

    public App() => InitializeComponent();

    protected override void OnLaunched(LaunchActivatedEventArgs args)
    {
        Resources.MergedDictionaries.Add(LinenTheme.Build());
        window = new Window { Title = "通讯录 · Linen UI" };
        window.AppWindow.Resize(new SizeInt32(900, 1000));
        window.Content = new Directory().Page();
        window.Activate();
    }
}

internal sealed class Directory
{
    private readonly (string Name, string Detail)[] people = [("林溪", "插画与绘本"), ("陈舟", "摄影"), ("程遥", "编辑")];
    private readonly HashSet<string> saved = ["陈舟"];
    private readonly TextBox field = Kit.Field("", "姓名或分工", "查找联系人");
    private readonly StatusView status = new();
    private readonly StackPanel list = Kit.Column(0);
    private readonly Dictionary<string, (ListEntry Row, TextBlock Action)> rows = [];
    private string scope = "everyone";
    private string view = "all";
    private readonly HashSet<string> collaborators = ["林溪", "陈舟"];

    public UIElement Page()
    {
        var host = new ScrollViewer { Background = Paint.Brush("paper"), RequestedTheme = ElementTheme.Light };
        var mode = Kit.Text("深色", Role.Label);
        mode.VerticalAlignment = VerticalAlignment.Center;
        var toggle = new Tap(Paint.Brush("paper"), Paint.Brush("surfaceSunken"))
        {
            Content = Kit.Line(6, Kit.LineIcon("SunMoon"), mode), BorderBrush = Paint.Brush("line"), BorderThickness = new Thickness(1),
            CornerRadius = Kit.Capsule(36), Padding = new Thickness(14, 8, 14, 8),
        };
        AutomationProperties.SetName(toggle, mode.Text);
        toggle.Click += (_, _) =>
        {
            Paint.Turn(!Paint.Dark);
            host.RequestedTheme = Paint.Dark ? ElementTheme.Dark : ElementTheme.Light;
            mode.Text = Paint.Dark ? "浅色" : "深色";
            AutomationProperties.SetName(toggle, mode.Text);
        };
        var groups = Kit.Choice("联系人分组", [new("everyone", "所有人"), new("team", "协作组")], scope, key => { scope = key; Show(); });
        var tabs = Kit.Tabs("联系人视图", [new("all", "全部"), new("saved", "常用")], view, key => { view = key; Show(); });
        var header = new PageHeader("通讯录", "编辑工作室", scope: groups, actions: toggle, navigation: tabs);
        field.TextChanged += (_, _) => Show();
        foreach (var (name, detail) in people)
        {
            var badge = new Border { Width = 40, Height = 40, CornerRadius = Kit.Capsule(40), Background = Paint.Brush("brandContainer") };
            var letter = Kit.Text(name[..1], Role.Body, "onBrandContainer", bold: true);
            letter.HorizontalAlignment = HorizontalAlignment.Center;
            letter.VerticalAlignment = VerticalAlignment.Center;
            badge.Child = letter;
            var action = Kit.Text("", Role.Label, "brand", wrap: true);
            var row = Kit.ListRow(name, detail, leading: badge, value: action, open: () => Change(name, detail));
            rows.Add(name, (row, action));
            list.Children.Add(row);
        }
        var hint = Kit.Text("选择联系人可加入或移出常用列表。", Role.Label, "muted", wrap: true);
        hint.Visibility = Visibility.Collapsed;
        var help = Kit.Disclosure("使用说明", false, open => hint.Visibility = open ? Visibility.Visible : Visibility.Collapsed);
        var body = Kit.Column(Paint.Number("space", "xl"), header,
            new FormField("查找联系人", field), list, status, Kit.Column(0, help, hint));
        body.Padding = new Thickness(24, 36, 24, 36);
        body.MaxWidth = Paint.Number("layout", "reading");
        host.Content = body;
        Show();
        return host;
    }

    private void Show()
    {
        var count = 0;
        foreach (var (name, detail) in people)
        {
            var (row, action) = rows[name];
            var visible = (scope == "everyone" || collaborators.Contains(name)) &&
                (view == "all" || saved.Contains(name)) && (name + detail).Contains(field.Text.Trim());
            row.Visibility = visible ? Visibility.Visible : Visibility.Collapsed;
            action.Text = saved.Contains(name) ? "移出常用" : "加入常用";
            AutomationProperties.SetName(row.Command!, $"{name} · {detail} · {action.Text}");
            if (visible) count++;
        }
        if (count == 0) status.Show(MessageKind.Empty, field.Text.Length > 0 ? "没有匹配的联系人" : "还没有常用联系人");
        else status.Show(MessageKind.Information, $"{count} 位联系人 · {saved.Count(name => rows[name].Row.Visibility == Visibility.Visible)} 位常用");
    }

    private async void Change(string name, string detail)
    {
        var remove = saved.Contains(name);
        var action = remove ? "移出" : "加入";
        if (!await Kit.Confirm(field.XamlRoot, $"{action}常用联系人？", $"{name} · {detail}", action, "取消")) return;
        if (remove) saved.Remove(name);
        else saved.Add(name);
        Show();
        status.Show(MessageKind.Success, $"已将{name}{action}常用联系人。");
        if (rows[name].Row.Visibility != Visibility.Visible) field.Focus(FocusState.Keyboard);
    }
}
