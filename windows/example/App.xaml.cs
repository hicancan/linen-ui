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
    private readonly TextBlock status = Kit.Notice("3 位联系人 · 1 位常用");
    private readonly StackPanel list = Kit.Column(0);
    private readonly Dictionary<string, (FrameworkElement Row, TextBlock Action)> rows = [];
    private bool all = true;

    public UIElement Page()
    {
        var host = new ScrollViewer { Background = Paint.Brush("paper"), RequestedTheme = ElementTheme.Light };
        var mode = Kit.Text("深色", Role.Label);
        var toggle = new Tap(Paint.Brush("paper"), Paint.Brush("surfaceSunken"))
        {
            Content = mode, BorderBrush = Paint.Brush("line"), BorderThickness = new Thickness(1),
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
        var tabs = Kit.Tabs(new[] { ("all", "全部"), ("saved", "常用") }, "all", key => { all = key == "all"; Show(); });
        field.TextChanged += (_, _) => Show();
        foreach (var (name, detail) in people)
        {
            var badge = new Border { Width = 40, Height = 40, CornerRadius = Kit.Capsule(40), Background = Paint.Brush("brandContainer") };
            var letter = Kit.Text(name[..1], Role.Body, "onBrandContainer", bold: true);
            letter.HorizontalAlignment = HorizontalAlignment.Center;
            letter.VerticalAlignment = VerticalAlignment.Center;
            badge.Child = letter;
            var action = Kit.Text("", Role.Label, "brand");
            action.VerticalAlignment = VerticalAlignment.Center;
            var content = new Grid { ColumnSpacing = 12, Padding = new Thickness(0, 0, 10, 0) };
            content.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
            content.ColumnDefinitions.Add(new ColumnDefinition());
            content.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
            content.Children.Add(badge);
            var text = Kit.Column(2, Kit.Text(name, wrap:true), Kit.Text(detail, Role.Label, "muted", wrap:true));
            Grid.SetColumn(text, 1); content.Children.Add(text);
            Grid.SetColumn(action, 2); content.Children.Add(action);
            var row = Kit.Row("", content, () => Change(name, detail));
            rows.Add(name, (row, action));
            list.Children.Add(row);
        }
        var hint = Kit.Text("选择联系人可加入或移出常用列表。", Role.Label, "muted", wrap: true);
        hint.Visibility = Visibility.Collapsed;
        var help = Kit.Disclosure("使用说明", false, open => hint.Visibility = open ? Visibility.Visible : Visibility.Collapsed);
        var body = Kit.Column(Paint.Number("space", "xl"), Kit.Heading("通讯录", "编辑工作室", toggle), tabs,
            Kit.Column(4, Kit.Text("查找联系人", Role.Label, "muted"), field), list, status, Kit.Column(0, help, hint));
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
            var visible = (all || saved.Contains(name)) && (name + detail).Contains(field.Text.Trim());
            row.Visibility = visible ? Visibility.Visible : Visibility.Collapsed;
            action.Text = saved.Contains(name) ? "移出常用" : "加入常用";
            AutomationProperties.SetName(row, $"{name} · {detail} · {action.Text}");
            if (visible) count++;
        }
        status.Text = count == 0
            ? (field.Text.Length > 0 ? "没有匹配的联系人" : "还没有常用联系人")
            : $"{people.Length} 位联系人 · {saved.Count} 位常用";
    }

    private async void Change(string name, string detail)
    {
        var remove = saved.Contains(name);
        var action = remove ? "移出" : "加入";
        if (!await Kit.Confirm(field.XamlRoot, $"{action}常用联系人？", $"{name} · {detail}", action, "取消")) return;
        if (remove) saved.Remove(name);
        else saved.Add(name);
        Show();
        status.Text = $"已将{name}{action}常用联系人。";
        if (rows[name].Row.Visibility != Visibility.Visible) field.Focus(FocusState.Keyboard);
    }
}
