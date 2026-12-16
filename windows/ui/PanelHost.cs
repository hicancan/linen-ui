using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;
using Windows.System;

namespace Linen.UI;

/// <summary>Put this last in the root Grid. Commands open near the caller, forms in the centre.
/// Both share one back stack and turn into a bottom sheet when there is no horizontal room.</summary>
public sealed partial class PanelHost : Grid
{
    private sealed record Entry(string Title, FrameworkElement Body, double Width, bool Menu, Action? Closed)
    {
        public StackPanel? Content;
        public double Offset;
        public Control? Restore;
    }

    private readonly Stack<Entry> stack = new();
    private readonly Grid backdrop = new();
    private readonly Border card = new() { Shadow = new ThemeShadow(), Translation = new(0, 0, 48) };
    private readonly ScrollViewer scroll = new()
    {
        VerticalScrollBarVisibility = ScrollBarVisibility.Auto, HorizontalScrollMode = ScrollMode.Disabled,
        HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled, IsTabStop = true,
        TabFocusNavigation = KeyboardNavigationMode.Cycle
    };
    private readonly string backLabel, closeLabel;
    private Control? opener;
    private bool keyboard;

    public PanelHost(string backLabel, string closeLabel)
    {
        this.backLabel = backLabel;
        this.closeLabel = closeLabel;
        Visibility = Visibility.Collapsed;
        Children.Add(backdrop);
        card.Child = scroll;
        card.Background = Paint.Brush("paper");
        card.BorderBrush = Paint.Brush("line");
        card.BorderThickness = new Thickness(1);
        Children.Add(card);
        backdrop.Tapped += (_, e) => { e.Handled = true; Close(); };
        SizeChanged += (_, _) => Place();
        KeyDown += (_, e) =>
        {
            if (e.Key is not (VirtualKey.Escape or VirtualKey.GoBack) || !IsOpen) return;
            e.Handled = true;
            Back();
        };
    }

    /// <summary>Return false to defer a dismissal, e.g. while a draft awaits confirmation.
    /// The argument is the number of entries that would remain open.</summary>
    public Func<int, bool>? CanLeave { get; set; }
    public int Depth => stack.Count;
    public bool IsMenu => stack.TryPeek(out var page) && page.Menu;
    /// <summary>Rebuild just the visible page after the caller updates its data.</summary>
    public void Refresh(FrameworkElement body)
    {
        if (!stack.TryPeek(out var current) || ReferenceEquals(current.Body, body)) return;
        stack.Pop();
        var page = current with { Body = body, Offset = scroll.VerticalOffset, Content = null, Restore = null };
        stack.Push(page);
        Present(page);
    }
    public bool IsOpen => Depth != 0;

    public void Menu(Control opener, string title, FrameworkElement body, double width = 380, Action? closed = null) =>
        Push(opener, new(title, body, width, true, closed));

    public void Sheet(Control opener, string title, FrameworkElement body, double width = 460, Action? closed = null) =>
        Push(opener, new(title, body, width, false, closed));

    private void Push(Control trigger, Entry entry)
    {
        if (stack.TryPeek(out var previous))
        {
            previous.Offset = scroll.VerticalOffset;
            previous.Restore = trigger;
        }
        else
        {
            opener = trigger;
            keyboard = trigger.FocusState == FocusState.Keyboard;
        }
        stack.Push(entry);
        Present(entry);
    }

    public void Back()
    {
        if (!IsOpen || CanLeave?.Invoke(Depth - 1) == false) return;
        var previous = stack.Pop();
        if (stack.TryPeek(out var parent)) Present(parent);
        else Dismiss();
        previous.Closed?.Invoke();
    }

    public void Close()
    {
        if (!IsOpen || CanLeave?.Invoke(0) == false) return;
        var pages = stack.ToArray();
        stack.Clear();
        Dismiss();
        foreach (var page in pages) page.Closed?.Invoke();
    }

    private void Dismiss()
    {
        Visibility = Visibility.Collapsed;
        scroll.Content = null;
        var target = opener;
        opener = null;
        if (target is { IsLoaded: true, IsEnabled: true })
            target.Focus(keyboard ? FocusState.Keyboard : FocusState.Programmatic);
    }

    private static Tap IconButton(string name, string icon, Action act)
    {
        var button = Kit.Button(name, act, icon, iconOnly: true);
        button.Ground(Paint.Clear, Paint.Brush("surfaceSunken"));
        button.BorderThickness = new Thickness(0);
        return button;
    }

    private void Present(Entry page)
    {
        AutomationProperties.SetName(scroll, page.Title);
        scroll.Content = page.Content ??= Build(page);
        Visibility = Visibility.Visible;
        Place();
    }

    private StackPanel Build(Entry page)
    {
        // Each stack entry owns its controls, including unsaved fields and the focused row.
        var heading = Kit.Text(page.Title, Role.Heading, wrap: true);
        var bar = new Grid { ColumnSpacing = Paint.Number("space", "s") };
        bar.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        bar.ColumnDefinitions.Add(new ColumnDefinition());
        bar.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        if (Depth > 1) bar.Children.Add(IconButton(backLabel, "M10 3 L5 8 L10 13", Back));
        heading.VerticalAlignment = VerticalAlignment.Center;
        Grid.SetColumn(heading, 1);
        bar.Children.Add(heading);
        var close = IconButton(closeLabel, "M3 3 L13 13 M3 13 L13 3", Close);
        Grid.SetColumn(close, 2);
        bar.Children.Add(close);

        var content = Kit.Column(Paint.Number("space", "m"), bar);
        content.Padding = new Thickness(Paint.Number("space", "l"));
        content.Children.Add(page.Body);
        content.Loaded += (_, _) =>
        {
            if (!ReferenceEquals(scroll.Content, content)) return;
            scroll.ChangeView(null, page.Offset, null, true);
            var target = page.Restore is { IsLoaded: true, IsEnabled: true } ? page.Restore
                : FocusManager.FindFirstFocusableElement(page.Body) as Control ?? close;
            target.Focus(keyboard ? FocusState.Keyboard : FocusState.Programmatic);
        };
        return content;
    }

    private void Place()
    {
        if (!stack.TryPeek(out var page) || ActualWidth <= 0 || ActualHeight <= 0) return;
        var compact = ActualWidth < Paint.Number("layout", "compact");
        var side = page.Menu && !compact;
        var gap = Paint.Number("space", "m");
        double top = gap, right = gap;
        card.Width = compact ? ActualWidth : Math.Min(page.Width, Math.Max(0, ActualWidth - 2 * gap));
        if (side && opener is { IsLoaded: true })
        {
            var corner = opener.TransformToVisual(this).TransformPoint(new(opener.ActualWidth, opener.ActualHeight));
            top = Math.Clamp(corner.Y + Paint.Number("space", "s"), gap, Math.Max(gap, ActualHeight - 240));
            right = Math.Clamp(ActualWidth - corner.X, gap, Math.Max(gap, ActualWidth - card.Width - gap));
        }
        backdrop.Background = side ? Paint.Clear : Paint.Brush("scrim");
        card.HorizontalAlignment = side ? HorizontalAlignment.Right : HorizontalAlignment.Center;
        card.VerticalAlignment = side ? VerticalAlignment.Top : compact ? VerticalAlignment.Bottom : VerticalAlignment.Center;
        card.Margin = side ? new Thickness(0, top, right, 0) : new Thickness(0);
        card.MaxHeight = Math.Max(0, side ? ActualHeight - top - gap : ActualHeight - 2 * gap);
        var radius = Paint.Number("radius", "sheet");
        card.CornerRadius = compact ? new CornerRadius(radius, radius, 0, 0) : new CornerRadius(radius);
    }
}
