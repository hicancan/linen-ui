using Microsoft.UI.Input;
using Microsoft.UI.Text;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Automation.Provider;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Shapes;
using Windows.System;

namespace Linen.UI;

/// <summary>A stable key, its visible label, and optional context independent of the selected state.</summary>
public sealed record Option(string Key, string Label, string? Note = null, string? DisabledReason = null)
{
    internal static void Validate(IReadOnlyList<Option> options)
    {
        if (options.Any(o => string.IsNullOrWhiteSpace(o.Key) || string.IsNullOrWhiteSpace(o.Label)) ||
            options.Select(o => o.Key).Distinct(StringComparer.Ordinal).Count() != options.Count)
            throw new ArgumentException("Provide labels and non-empty, distinct option keys.", nameof(options));
    }
}

internal enum SelectionStyle { Segment, Tabs, Filter, Menu }

public static partial class Kit
{
    public static SelectionGroup Choice(string label, IReadOnlyList<Option> options, string chosen, Action<string> pick) =>
        new(label, options, chosen, pick, SelectionStyle.Segment, 2, null);

    public static SelectionGroup Tabs(string label, IReadOnlyList<Option> tabs, string chosen, Action<string> pick,
        double gap = 22, string? separateBefore = null) => new(label, tabs, chosen, pick, SelectionStyle.Tabs, gap, separateBefore);

    public static SelectionGroup TextFilter(string label, IReadOnlyList<Option> options, string chosen, Action<string> pick) =>
        new(label, options, chosen, pick, SelectionStyle.Filter, Paint.Number("space", "m"), null);

    public static SelectionGroup TextFilter(IReadOnlyList<(string Key, string Label)> options, string chosen, Action<string> pick, string label = "") =>
        TextFilter(label, options.Select(o => new Option(o.Key, o.Label)).ToArray(), chosen, pick);

    public static SelectionGroup Choice(IReadOnlyList<(string Key, string Label)> options, string chosen, Action<string> pick, string label = "") =>
        Choice(label, options.Select(o => new Option(o.Key, o.Label)).ToArray(), chosen, pick);

    public static SelectionGroup Tabs(IReadOnlyList<(string Key, string Label)> tabs, string chosen, Action<string> pick,
        double gap = 22, string? separateBefore = null, string label = "") =>
        Tabs(label, tabs.Select(o => new Option(o.Key, o.Label)).ToArray(), chosen, pick, gap, separateBefore);
}

/// <summary>One stop in the tab sequence. The caller can restore a key without firing a second action.</summary>
public sealed partial class SelectionGroup : Grid
{
    private readonly List<SelectionButton> items = [];
    private readonly Action<string> changed;
    internal SelectionStyle Mode { get; }
    internal bool Tabs => Mode == SelectionStyle.Tabs;
    public bool FocusSelection(FocusState state = FocusState.Keyboard) => items.Find(item => item.IsTabStop)?.Focus(state) == true;
    private SelectionButton selected = null!;

    internal SelectionGroup(string label, IReadOnlyList<Option> options, string chosen, Action<string> pick,
        SelectionStyle mode, double gap, string? separateBefore)
    {
        Option.Validate(options);
        Mode = mode;
        changed = pick;
        AutomationProperties.SetName(this, label);
        Panel row = mode == SelectionStyle.Menu ? new StackPanel() :
            new WrapRow { Gap = gap, RowGap = mode == SelectionStyle.Segment ? gap : 0, EqualHeight = true };
        if (Tabs)
        {
            BorderThickness = new Thickness(0, 0, 0, 1);
            BorderBrush = Paint.Brush("line");
        }
        else if (mode == SelectionStyle.Segment)
        {
            Background = Paint.Brush("surfaceSunken");
            Padding = new Thickness(2);
            HorizontalAlignment = HorizontalAlignment.Left;
            CornerRadius = new CornerRadius(Paint.Number("radius", "control"));
        }
        Children.Add(row);
        foreach (var option in options)
        {
            var button = new SelectionButton(this, option, option.Key == separateBefore);
            items.Add(button);
            AutomationProperties.SetPositionInSet(button, items.Count);
            AutomationProperties.SetSizeOfSet(button, options.Count);
            row.Children.Add(button);
        }
        SelectedKey = chosen;
    }

    public string SelectedKey
    {
        get => selected.Key;
        set
        {
            var target = items.Find(b => b.Key == value) ?? throw new ArgumentException("Unknown selection.", nameof(value));
            if (selected == target) return;
            selected = target;
            var entry = target.IsEnabled ? target : items.Find(b => b.IsEnabled);
            foreach (var item in items) item.Select(item == selected, item == entry);
        }
    }

    internal void Choose(SelectionButton button)
    {
        if (!button.IsEnabled || (selected == button && Mode != SelectionStyle.Menu)) return;
        SelectedKey = button.Key;
        changed(button.Key);
    }

    internal void Move(SelectionButton from, VirtualKey key)
    {
        int step = key is VirtualKey.Left or VirtualKey.Up or VirtualKey.End ? -1 : 1;
        int index = key == VirtualKey.Home ? -1 : key == VirtualKey.End ? 0 : items.IndexOf(from);
        for (int i = 0; i < items.Count; i++)
        {
            index = (index + step + items.Count) % items.Count;
            var next = items[index];
            if (!next.IsEnabled) continue;
            if (Mode == SelectionStyle.Menu) from.IsTabStop = false;
            next.IsTabStop = true;
            next.Focus(FocusState.Keyboard);
            if (Mode != SelectionStyle.Menu) Choose(next);
            return;
        }
    }

    protected override AutomationPeer OnCreateAutomationPeer() => new Peer(this);

    private sealed partial class Peer(SelectionGroup owner) : FrameworkElementAutomationPeer(owner), ISelectionProvider
    {
        protected override AutomationControlType GetAutomationControlTypeCore() =>
            owner.Tabs ? AutomationControlType.Tab : AutomationControlType.Group;
        protected override object GetPatternCore(PatternInterface pattern) =>
            pattern == PatternInterface.Selection ? this : base.GetPatternCore(pattern);
        public bool CanSelectMultiple => false;
        public bool IsSelectionRequired => true;
        public IRawElementProviderSimple[] GetSelection() => [ProviderFromPeer(CreatePeerForElement(owner.selected))];
    }
}

public sealed partial class SelectionButton : ToggleButton
{
    private readonly SelectionGroup group;
    private readonly TextBlock text;
    private readonly TextBlock? note, reason;
    private readonly FrameworkElement? indicator;
    public string Key { get; }

    internal SelectionButton(SelectionGroup group, Option option, bool divider)
    {
        Key = option.Key;
        this.group = group;
        var tab = group.Tabs;
        var menu = group.Mode == SelectionStyle.Menu;
        var inset = tab ? 0 : group.Mode == SelectionStyle.Filter ? 2 : 10;
        UseSystemFocusVisuals = true;
        MinWidth = tab ? 32 : Paint.Number("size", "target");
        MinHeight = Paint.Number("size", "control");
        Padding = new Thickness(inset, 0, inset, 0);
        HorizontalAlignment = menu ? HorizontalAlignment.Stretch : HorizontalAlignment.Left;
        CornerRadius = new CornerRadius(tab ? 0 : Paint.Number("radius", "control") - 2);
        HorizontalContentAlignment = HorizontalAlignment.Stretch;
        VerticalContentAlignment = VerticalAlignment.Stretch;
        BorderThickness = new Thickness(1);
        BorderBrush = Paint.Clear;
        var cell = new Grid();
        text = Kit.Text(option.Label, Role.Label, wrap: true);
        text.TextAlignment = menu ? TextAlignment.Left : TextAlignment.Center;
        var words = new WrapRow { Gap = 6, RowGap = 2, HorizontalAlignment = menu ? HorizontalAlignment.Left : HorizontalAlignment.Center };
        words.Children.Add(text);
        if (!string.IsNullOrEmpty(option.Note))
        {
            note = Kit.Text(option.Note, Role.Caption, wrap: true);
            words.Children.Add(note);
        }
        var body = Kit.Column(2, words);
        body.VerticalAlignment = VerticalAlignment.Center;
        body.Padding = new Thickness(divider ? 12 : 0, 5, 0, 5);
        cell.Children.Add(body);
        if (!string.IsNullOrEmpty(option.DisabledReason))
        {
            IsEnabled = false;
            reason = Kit.Text(option.DisabledReason, Role.Caption, "muted", wrap: true);
            body.Children.Add(reason);
            AutomationProperties.SetHelpText(this, option.DisabledReason);
        }
        if (divider)
            cell.Children.Add(new Border { Width = 1, Height = 16, Background = Paint.Brush("line"),
                HorizontalAlignment = HorizontalAlignment.Left, VerticalAlignment = VerticalAlignment.Center });
        if (tab)
        {
            indicator = new Rectangle { Height = 2, Fill = Paint.Brush("brand"), VerticalAlignment = VerticalAlignment.Bottom };
            cell.Children.Add(indicator);
        }
        if (menu)
        {
            cell.ColumnSpacing = Paint.Number("space", "m");
            cell.ColumnDefinitions.Add(new ColumnDefinition());
            cell.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(16) });
            indicator = Kit.Icon("M2.5,8 L6,11.5 L13.5,4", 16, "brand");
            Grid.SetColumn(indicator, 1);
            cell.Children.Add(indicator);
        }
        Content = cell;
        ProtectedCursor = InputSystemCursor.Create(IsEnabled ? InputSystemCursorShape.Hand : InputSystemCursorShape.Arrow);
        AutomationProperties.SetAutomationId(this, option.Key);
        AutomationProperties.SetName(this, string.IsNullOrEmpty(option.Note) ? option.Label : $"{option.Label} · {option.Note}");
        RegisterPropertyChangedCallback(IsPressedProperty, (_, _) => Feedback());
        if (menu) RegisterPropertyChangedCallback(IsPointerOverProperty, (_, _) => Feedback());
        Click += (_, _) => group.Choose(this);
        KeyDown += (_, e) =>
        {
            if (e.Key is VirtualKey.Left or VirtualKey.Right or VirtualKey.Home or VirtualKey.End or VirtualKey.Up or VirtualKey.Down)
            {
                e.Handled = true;
                group.Move(this, e.Key);
            }
        };
    }

    // An activation cannot deselect the only selected option, even transiently.
    protected override void OnToggle() { }

    private void Feedback()
    {
        var segment = group.Mode == SelectionStyle.Segment && IsChecked == true;
        BorderBrush = IsPressed ? Paint.Brush("brand") : segment ? Paint.Brush("line") : Paint.Clear;
        Background = segment ? Paint.Brush("surfaceRaised")
            : group.Mode == SelectionStyle.Menu && IsChecked == true ? Paint.Brush("brandContainer")
            : group.Mode == SelectionStyle.Menu && IsEnabled && IsPointerOver ? Paint.Brush("surfaceSunken") : Paint.Clear;
    }

    internal void Select(bool selected, bool entry)
    {
        IsTabStop = entry;
        var changed = IsChecked != selected;
        IsChecked = selected;
        text.FontWeight = selected ? FontWeights.SemiBold : FontWeights.Normal;
        text.Foreground = Paint.Brush(selected ? group.Mode switch
        {
            SelectionStyle.Segment => "ink",
            SelectionStyle.Menu => "onBrandContainer",
            _ => "brand"
        } : group.Mode == SelectionStyle.Menu && IsEnabled ? "ink" : "muted");
        if (note != null) note.Foreground = Paint.Brush("muted");
        if (reason != null) reason.Foreground = Paint.Brush("muted");
        if (indicator != null) indicator.Visibility = selected ? Visibility.Visible : Visibility.Collapsed;
        Feedback();
        if (changed && FrameworkElementAutomationPeer.FromElement(this) is Peer peer)
            peer.RaisePropertyChangedEvent(SelectionItemPatternIdentifiers.IsSelectedProperty, !selected, selected);
    }

    protected override AutomationPeer OnCreateAutomationPeer() => new Peer(this);

    private sealed partial class Peer(SelectionButton item) : FrameworkElementAutomationPeer(item), ISelectionItemProvider
    {
        protected override AutomationControlType GetAutomationControlTypeCore() =>
            item.group.Tabs ? AutomationControlType.TabItem : AutomationControlType.RadioButton;
        protected override object GetPatternCore(PatternInterface pattern) =>
            pattern == PatternInterface.SelectionItem ? this : base.GetPatternCore(pattern);
        public bool IsSelected => item.IsChecked == true;
        public IRawElementProviderSimple SelectionContainer => ProviderFromPeer(CreatePeerForElement(item.group));
        public void Select() => item.group.Choose(item);
        public void AddToSelection() => Select();
        public void RemoveFromSelection() { }
    }
}
