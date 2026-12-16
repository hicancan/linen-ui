using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Automation.Provider;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Shapes;

namespace Linen.UI;

public sealed partial class ListEntry : Grid
{
    public Tap? Command { get; internal set; }
}

public static partial class Kit
{
    /// <summary>The trailing control has its own hit target. A row command never wraps another button.</summary>
    public static ListEntry ListRow(string title, string? detail = null, FrameworkElement? leading = null, FrameworkElement? trailing = null,
        Action? open = null, string? disabledReason = null, string? actionLabel = null, TextBlock? value = null)
    {
        var grid = new ListEntry { BorderBrush = Paint.Brush("line"), BorderThickness = new Thickness(0, 1, 0, 0) };
        grid.ColumnDefinitions.Add(new ColumnDefinition());
        var text = Column(Paint.Number("space", "xs"), Text(title, Role.Body, wrap: true));
        if (!string.IsNullOrEmpty(detail)) text.Children.Add(Text(detail, Role.Label, "muted", wrap: true));
        if (!string.IsNullOrEmpty(disabledReason)) text.Children.Add(Text(disabledReason, Role.Caption, "muted", wrap: true));
        var main = new Grid
        {
            Padding = new Thickness(0, Paint.Number("space", "s"), 0, Paint.Number("space", "s")),
            MinHeight = Paint.Number("size", "target"), ColumnSpacing = Paint.Number("space", "m")
        };
        if (leading != null)
        {
            main.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
            leading.VerticalAlignment = VerticalAlignment.Center;
            main.Children.Add(leading);
        }
        Grid.SetColumn(text, main.ColumnDefinitions.Count);
        main.ColumnDefinitions.Add(new ColumnDefinition());
        main.Children.Add(text);
        if (value != null)
        {
            value.VerticalAlignment = VerticalAlignment.Center;
            Grid.SetColumn(value, main.ColumnDefinitions.Count);
            main.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
            main.Children.Add(value);
        }
        if (open != null)
        {
            if (trailing == null && value == null)
            {
                var arrow = Icon(Chevron, 14, "faint");
                arrow.VerticalAlignment = VerticalAlignment.Center;
                Grid.SetColumn(arrow, main.ColumnDefinitions.Count);
                main.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
                main.Children.Add(arrow);
            }
            var button = new Tap(Paint.Clear, Paint.Brush("surfaceSunken")) { Content = main, IsEnabled = string.IsNullOrEmpty(disabledReason) };
            AutomationProperties.SetName(button, actionLabel ?? string.Join(" · ", new[] { title, detail, value?.Text }.Where(t => !string.IsNullOrEmpty(t))));
            if (!button.IsEnabled) AutomationProperties.SetHelpText(button, disabledReason);
            button.Click += (_, _) => open();
            grid.Command = button;
            grid.Children.Add(button);
        }
        else grid.Children.Add(main);
        if (trailing is { } tail)
        {
            grid.ColumnSpacing = Paint.Number("space", "m");
            grid.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
            tail.VerticalAlignment = VerticalAlignment.Center;
            Grid.SetColumn(tail, 1);
            grid.Children.Add(tail);
        }
        return grid;
    }

    public static SwitchButton Switch(bool on, Action<bool> turn, string label) => new(on, turn, label);
}

/// <summary>Single Boolean value surfaced through the native toggle pattern.</summary>
public sealed partial class SwitchButton : Tap
{
    private readonly Ellipse knob = new() { Width = 18, Height = 18, HorizontalAlignment = HorizontalAlignment.Left };
    private readonly Border track = new() { Width = 36, Height = 22, CornerRadius = new CornerRadius(11), VerticalAlignment = VerticalAlignment.Center };
    private bool value;

    internal SwitchButton(bool on, Action<bool> turn, string label)
    {
        MinWidth = MinHeight = Paint.Number("size", "target");
        track.Child = knob;
        Content = track;
        AutomationProperties.SetName(this, label);
        IsOn = on;
        Click += (_, _) => Toggle();
        change = turn;
    }

    private readonly Action<bool> change;
    public bool IsOn
    {
        get => value;
        set
        {
            var changed = this.value != value;
            this.value = value;
            knob.Fill = Paint.Brush(value ? "onBrand" : "paper");
            knob.Margin = new Thickness(value ? 16 : 2, 0, 0, 0);
            track.Background = Paint.Brush(value ? "brand" : "line");
            if (changed && FrameworkElementAutomationPeer.FromElement(this) is Peer peer)
                peer.RaisePropertyChangedEvent(TogglePatternIdentifiers.ToggleStateProperty, State(!value), State(value));
        }
    }

    private static ToggleState State(bool on) => on ? ToggleState.On : ToggleState.Off;
    private void Toggle()
    {
        if (!IsEnabled) return;
        IsOn = !IsOn;
        change(IsOn);
    }

    protected override AutomationPeer OnCreateAutomationPeer() => new Peer(this);

    private sealed partial class Peer(SwitchButton owner) : FrameworkElementAutomationPeer(owner), IToggleProvider
    {
        protected override AutomationControlType GetAutomationControlTypeCore() => AutomationControlType.Button;
        protected override object GetPatternCore(PatternInterface pattern) =>
            pattern == PatternInterface.Toggle ? this : base.GetPatternCore(pattern);
        public ToggleState ToggleState => State(owner.IsOn);
        public void Toggle() => owner.Toggle();
    }
}
