using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Automation.Provider;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Media.Animation;
using Windows.UI.ViewManagement;

namespace Linen.UI;

public static partial class Kit
{
    public static DisclosureButton Disclosure(string label, bool expanded, Action<bool> onChange, UIElement? summary = null) =>
        new(label, expanded, onChange, summary ?? Text(label, Role.Label, wrap: true));
}

/** A focusable header. Sibling closures can update Expanded without invoking the user's action again. */
public sealed partial class DisclosureButton : Tap
{
    private readonly Action<bool> changed;
    private readonly RotateTransform angle = new() { CenterX = 7, CenterY = 7 };
    private readonly Storyboard motion = new();
    private bool open;

    internal DisclosureButton(string label, bool expanded, Action<bool> onChange, UIElement summary)
        : base(Paint.Clear, Paint.Faded("surfaceSunken", .55))
    {
        changed = onChange;
        open = expanded;
        angle.Angle = expanded ? 90 : 0;
        var arrow = Kit.Icon(Kit.Chevron, 14, "muted");
        arrow.RenderTransform = angle;
        arrow.VerticalAlignment = VerticalAlignment.Center;
        var line = new Grid { ColumnSpacing = 8, VerticalAlignment = VerticalAlignment.Center };
        line.ColumnDefinitions.Add(new ColumnDefinition());
        line.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        line.Children.Add(summary);
        Grid.SetColumn(arrow, 1);
        line.Children.Add(arrow);
        Content = line;
        MinHeight = Paint.Number("size", "control");
        Padding = new Thickness(0, 8, 0, 8);
        AutomationProperties.SetName(this, label);
        Click += (_, _) => Select(!open);
    }

    public bool Expanded
    {
        get => open;
        set
        {
            if (open == value) return;
            open = value;
            var from = angle.Angle;
            motion.Stop();
            angle.Angle = value ? 90 : 0;
            if (IsLoaded && new UISettings().AnimationsEnabled)
            {
                var turn = new DoubleAnimation
                {
                    From = from, To = angle.Angle, FillBehavior = FillBehavior.Stop,
                    Duration = TimeSpan.FromMilliseconds(Paint.Number("motion", "quick")),
                    EasingFunction = new QuadraticEase { EasingMode = EasingMode.EaseOut }
                };
                Storyboard.SetTarget(turn, angle);
                Storyboard.SetTargetProperty(turn, "Angle");
                motion.Children.Clear();
                motion.Children.Add(turn);
                motion.Begin();
            }
            if (FrameworkElementAutomationPeer.FromElement(this) is Peer peer)
                peer.RaisePropertyChangedEvent(ExpandCollapsePatternIdentifiers.ExpandCollapseStateProperty, State(!value), State(value));
        }
    }

    private static ExpandCollapseState State(bool expanded) =>
        expanded ? ExpandCollapseState.Expanded : ExpandCollapseState.Collapsed;

    private void Select(bool value)
    {
        if (!IsEnabled || open == value) return;
        Expanded = value;
        changed(value);
    }

    protected override AutomationPeer OnCreateAutomationPeer() => new Peer(this);

    private sealed partial class Peer(DisclosureButton button) : ButtonAutomationPeer(button), IExpandCollapseProvider
    {
        protected override object GetPatternCore(PatternInterface pattern) =>
            pattern == PatternInterface.ExpandCollapse ? this : base.GetPatternCore(pattern);
        public ExpandCollapseState ExpandCollapseState => State(button.Expanded);
        public void Expand() => button.Select(true);
        public void Collapse() => button.Select(false);
    }
}
