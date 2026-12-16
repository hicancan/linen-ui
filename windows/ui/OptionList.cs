using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Windows.System;

namespace Linen.UI;

/// <summary>Its XAML style supplies both templates. Looking up and casting untyped
/// resource objects in managed code loses their projection in NativeAOT apps.</summary>
public sealed partial class OptionResults : ListView { }

/// <summary>A searchable single choice. Filtering changes the visible rows only.
/// Use in a PanelHost menu or on a page. Only realised rows construct controls.</summary>
public sealed partial class OptionList : StackPanel
{
    private readonly OptionResults results = new() { MaxHeight = 360, SelectionMode = ListViewSelectionMode.Single };
    private readonly TextBlock empty;
    private readonly Option[] all;
    private readonly Action<string> changed;
    private Option? selected;
    private bool updating;
    public TextBox Filter { get; }

    public OptionList(string label, IReadOnlyList<Option> options, string? chosen, Action<string> pick,
        string filterLabel, string emptyMessage)
    {
        // WinUI cannot bind every IReadOnlyList implementation. Keep the option instances
        // in one array so filtering and clearing the query restore the same selected object.
        all = options.ToArray();
        Option.Validate(all);
        changed = pick;
        Spacing = Paint.Number("space", "s");
        Filter = Kit.Field("", filterLabel, filterLabel);
        empty = Kit.Notice(emptyMessage);
        Children.Add(Kit.SearchField(Filter));
        Children.Add(results);
        Children.Add(empty);
        AutomationProperties.SetName(results, label);
        selected = Resolve(chosen);
        results.ContainerContentChanging += (_, e) =>
        {
            if (e.InRecycleQueue || e.Item is not Option item) return;
            var row = e.ItemContainer;
            var enabled = string.IsNullOrEmpty(item.DisabledReason);
            row.IsEnabled = enabled;
            if (row.ContentTemplateRoot is OptionView view) view.Show(item, item == selected);
            AutomationProperties.SetName(row, item.Note is { Length: > 0 } ? $"{item.Label} · {item.Note}" : item.Label);
            AutomationProperties.SetAutomationId(row, item.Key);
            AutomationProperties.SetHelpText(row, item.DisabledReason ?? "");
        };
        results.SelectionChanged += (_, _) =>
        {
            if (updating || Equals(results.SelectedItem, selected)) return;
            if (results.SelectedItem is not Option choice || !string.IsNullOrEmpty(choice.DisabledReason))
            {
                Restore();
                return;
            }
            Update(choice);
            changed(choice.Key);
        };
        Filter.TextChanged += (_, _) => Search();
        Filter.KeyDown += (_, e) =>
        {
            if (e.Key != VirtualKey.Down || results.Items.Count == 0) return;
            e.Handled = results.Focus(FocusState.Keyboard);
        };
        Loaded += (_, _) => Restore();
        Search();
    }

    public string? SelectedKey
    {
        get => selected?.Key;
        set { Update(Resolve(value)); Restore(); }
    }

    private Option? Resolve(string? key) => key == null ? null : all.FirstOrDefault(item => item.Key == key)
        ?? throw new ArgumentException("Unknown selection.", nameof(key));

    private void Update(Option? current)
    {
        void Show(Option? item, bool on)
        {
            if (item != null && results.ContainerFromItem(item) is ListViewItem { ContentTemplateRoot: OptionView view })
                view.Show(item, on);
        }
        Show(selected, false);
        selected = current;
        Show(selected, true);
    }

    private void Search()
    {
        var query = Filter.Text.Trim();
        var matches = query.Length == 0 ? all : all.Where(item =>
            item.Label.Contains(query, StringComparison.CurrentCultureIgnoreCase) ||
            item.Note?.Contains(query, StringComparison.CurrentCultureIgnoreCase) == true).ToArray();
        updating = true;
        results.ItemsSource = matches;
        results.Visibility = matches.Length == 0 ? Visibility.Collapsed : Visibility.Visible;
        empty.Visibility = matches.Length == 0 ? Visibility.Visible : Visibility.Collapsed;
        if (matches.Length == 0) Kit.Announce(empty);
        Restore();
    }

    private void Restore()
    {
        updating = true;
        var match = selected != null && results.Items.Contains(selected) ? selected : null;
        results.SelectedItem = match;
        if (match != null && results.IsLoaded) results.ScrollIntoView(match);
        updating = false;
    }
}

/// <summary>A recycled list row. The list item handles focus and selection.</summary>
public sealed partial class OptionView : StackPanel
{
    private readonly TextBlock label = Kit.Text("", wrap: true);
    private readonly TextBlock note = Kit.Text("", Role.Label, wrap: true);
    private readonly TextBlock reason = Kit.Text("", Role.Caption, wrap: true);

    public OptionView()
    {
        MinHeight = Paint.Number("size", "control");
        Padding = new Thickness(Paint.Number("space", "s"));
        CornerRadius = new CornerRadius(Paint.Number("radius", "tile"));
        Children.Add(label);
        Children.Add(note);
        Children.Add(reason);
    }

    internal void Show(Option item, bool selected)
    {
        Background = selected ? Paint.Brush("brandContainer") : Paint.Clear;
        label.Foreground = Paint.Brush(selected ? "onBrandContainer" : "ink");
        label.FontWeight = selected ? Microsoft.UI.Text.FontWeights.SemiBold : Microsoft.UI.Text.FontWeights.Normal;
        note.Foreground = reason.Foreground = Paint.Brush("muted");
        label.Text = item.Label;
        note.Text = item.Note ?? "";
        note.Visibility = note.Text.Length == 0 ? Visibility.Collapsed : Visibility.Visible;
        reason.Text = item.DisabledReason ?? "";
        reason.Visibility = reason.Text.Length == 0 ? Visibility.Collapsed : Visibility.Visible;
    }
}
