using Microsoft.UI.Text;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Documents;
using TextDecorations = Windows.UI.Text.TextDecorations;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;

using Microsoft.UI.Xaml.Markup;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Shapes;

using Microsoft.UI.Xaml.Controls.Primitives;
using Windows.System;

namespace Linen.UI;

public enum Role { Title, Heading, Body, Label, Caption }

/** A pressable surface: a button with no look of its own, which takes the look it is given and lightens under the pointer. */
public partial class Tap : Button
{
    private Brush rest;
    private Brush? hover;
    private bool over;
    public Tap(Brush? rest = null, Brush? hover = null)
    {
        this.rest = rest ?? Paint.Clear; this.hover = hover;
        ProtectedCursor = Microsoft.UI.Input.InputSystemCursor.Create(Microsoft.UI.Input.InputSystemCursorShape.Hand);
        Background = this.rest; BorderBrush = Paint.Clear; BorderThickness = new Thickness(0);
        Padding = new Thickness(0); HorizontalAlignment = HorizontalAlignment.Stretch; VerticalAlignment = VerticalAlignment.Stretch; HorizontalContentAlignment = HorizontalAlignment.Stretch; VerticalContentAlignment = VerticalAlignment.Stretch;
        MinWidth = 0; MinHeight = 0; IsTabStop = true; UseSystemFocusVisuals = true;
        PointerEntered += (_, _) => { over = true; Shade(); };
        PointerExited += (_, _) => { over = false; Shade(); };
        PointerCanceled += (_, _) => { over = false; Shade(); };
        // Pressed, it dims a little: the button's own pressed state, watched rather than its pointer events.
        RegisterPropertyChangedCallback(IsPressedProperty, (_, _) => Feedback());
        IsEnabledChanged += (_, _) => Feedback();
    }
    /** The ground at rest and under the pointer, changed when the thing it shows changes (chosen, open). */
    public void Ground(Brush rest, Brush? hover = null) { this.rest = rest; this.hover = hover; Shade(); }
    private void Feedback() => Opacity = !IsEnabled ? .52 : IsPressed ? .82 : 1;
    private void Shade() => Background = over && hover is not null ? hover : rest;
}

public static partial class Kit
{
    public const string Chevron = "M6,3.5 L10.5,8 L6,12.5";
    public const string Magnifier = "M14.5,9 A5.5,5.5 0 1 1 3.5,9 A5.5,5.5 0 1 1 14.5,9 Z M13.2,13.2 L16.5,16.5";
    // WinUI scales an oversized corner to both axes and draws an ellipse; a capsule uses half its actual height.
    public static CornerRadius Capsule(double height) => new(height / 2);
    public static double Size(Role role) => Paint.Number("type", Key(role), "size");
    private static string Key(Role role) => role switch { Role.Title => "title", Role.Heading => "heading", Role.Body => "body", Role.Label => "label", _ => "caption" };
    public static readonly FontFamily Mono = new("Cascadia Mono, Consolas");

    public static TextBlock Text(string text, Role role = Role.Body, string colour = "ink", bool bold = false, bool wrap = false)
    {
        var size = Size(role);
        var block = new TextBlock
        {
            Text = text, FontSize = size, Foreground = Paint.Brush(colour), LineHeight = Paint.Number("type", Key(role), "line"),
            LineStackingStrategy = LineStackingStrategy.BlockLineHeight, TextTrimming = wrap ? TextTrimming.None : TextTrimming.CharacterEllipsis,
            TextWrapping = wrap ? TextWrapping.Wrap : TextWrapping.NoWrap,
            FontWeight = bold || role is Role.Title or Role.Heading ? FontWeights.SemiBold : FontWeights.Normal,
        };
        if (role == Role.Title) block.CharacterSpacing = -15;
        Typography.SetNumeralAlignment(block, FontNumeralAlignment.Tabular);
        return block;
    }

    /** Stroked vector in a square of box units. */
    public static FrameworkElement Icon(string data, double size = 16, string colour = "ink", double box = 16, double stroke = 1.6, Brush? brush = null)
    {
        var path = new Microsoft.UI.Xaml.Shapes.Path
        {
            Data = (Geometry)XamlBindingHelper.ConvertValue(typeof(Geometry), data), Stroke = brush ?? Paint.Brush(colour), StrokeThickness = stroke,
            StrokeStartLineCap = PenLineCap.Round, StrokeEndLineCap = PenLineCap.Round, StrokeLineJoin = PenLineJoin.Round,
        };
        var canvas = new Canvas { Width = box, Height = box };
        canvas.Children.Add(path);
        return new Viewbox { Width = size, Height = size, Child = canvas, IsHitTestVisible = false };
    }

    /** The plain button of a page's header (.ib): 32 high, a hairline, the paper; an icon, words, or both. */
    public static Tap Button(string label, Action act, string? icon = null, double iconBox = 16, bool iconOnly = false)
    {
        var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        if (icon is not null) row.Children.Add(Icon(icon, 14, box: iconBox));
        if (!iconOnly) row.Children.Add(Text(label, Role.Label));
        var tap = new Tap(Paint.Brush("paper"), Paint.Brush("surfaceSunken"))
        {
            Content = row, Height = 32, MinWidth = 32, Padding = new Thickness(iconOnly ? 0 : 10, 0, iconOnly ? 0 : 10, 0),
            CornerRadius = Capsule(32), BorderBrush = Paint.Brush("line"), BorderThickness = new Thickness(1),
        };
        AutomationProperties.SetName(tap, label);
        tap.Click += (_, _) => act();
        return tap;
    }

    /** The primary action of a page or sheet: the shared control height, brand when it is the one to press. */
    public static Tap Action(string label, Action act, bool go = false, string colour = "ink")
    {
        var words = Text(label, Role.Label, go ? "onBrand" : colour, bold: true);
        words.HorizontalAlignment = HorizontalAlignment.Center; words.VerticalAlignment = VerticalAlignment.Center; words.FontSize = 14;
        var tap = new Tap(go ? Paint.Brush("brand") : Paint.Brush("paper"), go ? Paint.Mix("brand.hover", dark => Paint.Blend(Paint.Of("brand", dark), Paint.Of("ink", dark), .92)) : Paint.Brush("surfaceSunken"))
        {
            Content = words, Height = Paint.Number("size", "control"), Padding = new Thickness(16, 0, 16, 0), CornerRadius = go ? Capsule(Paint.Number("size", "control")) : new CornerRadius(Paint.Number("radius", "control")),
            BorderBrush = go ? Paint.Brush("brand") : Paint.Brush("line"), BorderThickness = new Thickness(1),
        };
        AutomationProperties.SetName(tap, label);
        tap.Click += (_, _) => act();
        return tap;
    }

    /** A secondary text action, with an optional small icon and a normal keyboard/pointer target. */
    public static Tap TextAction(string label, Action act, string? icon = null, string colour = "brand")
    {
        var words = Text(label, Role.Label, colour); words.FontSize = 14;
        var row = Line(5, icon is null ? [] : [Icon(icon, 14, colour)]);
        row.Children.Add(words); row.VerticalAlignment = VerticalAlignment.Center;
        var tap = new Tap(Paint.Clear, Paint.Brush("surfaceSunken")) { Content = row, MinHeight = Paint.Number("size", "control"), Padding = new Thickness(0, 4, 0, 4), CornerRadius = Capsule(Paint.Number("size", "control")), HorizontalAlignment = HorizontalAlignment.Left };
        AutomationProperties.SetName(tap, label); tap.Click += (_, _) => act(); return tap;
    }

    /** One choice among a few (.picks button): brand ground when chosen. */
    public static Tap Pick(string label, bool on, Action act, double height = 32)
    {
        var words = Text(label, Role.Label, on ? "onBrand" : "ink");
        words.HorizontalAlignment = HorizontalAlignment.Center; words.VerticalAlignment = VerticalAlignment.Center; words.FontSize = 13;
        var tap = new Tap(on ? Paint.Brush("brand") : Paint.Brush("paper"), on ? null : Paint.Brush("surfaceSunken"))
        {
            Content = words, Height = height, Padding = new Thickness(12, 0, 12, 0), CornerRadius = Capsule(height),
            BorderBrush = on ? Paint.Brush("brand") : Paint.Brush("line"), BorderThickness = new Thickness(1),
        };
        AutomationProperties.SetName(tap, label);
        tap.Click += (_, _) => act();
        return tap;
    }

    /** A row of choices that wraps. */
    public static Panel Picks(params UIElement[] picks)
    {
        var wrap = new WrapRow { Gap = 8 };
        foreach (var pick in picks) wrap.Children.Add(pick);
        return wrap;
    }

    public static FrameworkElement Tabs(IReadOnlyList<(string Key, string Label)> tabs, string chosen, Action<string> pick, double gap = 22, string? separateBefore = null) =>
        Options(tabs, chosen, pick, true, gap, separateBefore);

    public static FrameworkElement Choice(IReadOnlyList<(string Key, string Label)> options, string chosen, Action<string> pick) =>
        Options(options, chosen, pick, false, 2, null);

    private static FrameworkElement Options(IReadOnlyList<(string Key, string Label)> items, string chosen,
        Action<string> pick, bool tabs, double gap, string? separateBefore)
    {
        var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = gap };
        var buttons = new List<SelectionButton>();
        void Select(int index)
        {
            for (int i = 0; i < buttons.Count; i++) buttons[i].Select(i == index);
            var key = items[index].Key;
            if (key == chosen) return;
            chosen = key;
            pick(key);
        }
        for (int i = 0; i < items.Count; i++)
        {
            var (key, label) = items[i];
            if (key == separateBefore)
                row.Children.Add(new Border { Width = 1, Height = 16, Background = Paint.Brush("line"), VerticalAlignment = VerticalAlignment.Center });
            var index = i;
            var button = new SelectionButton(label, tabs);
            button.Select(key == chosen);
            button.Click += (_, _) => Select(index);
            button.KeyDown += (_, e) =>
            {
                int next = e.Key switch
                {
                    VirtualKey.Left => (index + buttons.Count - 1) % buttons.Count,
                    VirtualKey.Right => (index + 1) % buttons.Count,
                    VirtualKey.Home => 0,
                    VirtualKey.End => buttons.Count - 1,
                    _ => -1
                };
                if (next < 0) return;
                e.Handled = true;
                // A non-selected toggle is outside the tab sequence until it becomes the target.
                buttons[next].IsTabStop = true;
                buttons[next].Focus(FocusState.Keyboard);
                Select(next);
            };
            buttons.Add(button);
            row.Children.Add(button);
        }
        if (buttons.Count > 0 && !buttons.Any(b => b.IsTabStop)) buttons[0].IsTabStop = true;
        if (!tabs) return new Border { Child = row, HorizontalAlignment = HorizontalAlignment.Left, Padding = new Thickness(2),
            CornerRadius = new CornerRadius(Paint.Number("radius", "control")), Background = Paint.Brush("surfaceSunken") };
        var group = new Grid { BorderBrush = Paint.Brush("line"), BorderThickness = new Thickness(0, 0, 0, 1) };
        group.Children.Add(row);
        return group;
    }

    /** The switch (.toggle): 36 by 22, the line when off, the brand when on. */
    public static Tap Switch(bool on, Action<bool> turn, string label)
    {
        var knob = new Ellipse { Width = 18, Height = 18, Fill = new SolidColorBrush(Microsoft.UI.Colors.White), HorizontalAlignment = HorizontalAlignment.Left, Margin = new Thickness(on ? 16 : 2, 0, 0, 0) };
        var track = new Border { Width = 36, Height = 22, CornerRadius = new CornerRadius(11), Background = on ? Paint.Brush("brand") : Paint.Brush("line"), Child = knob };
        var tap = new Tap { Content = track, CornerRadius = new CornerRadius(11) };
        AutomationProperties.SetName(tap, label);
        tap.Click += (_, _) => turn(!on);
        return tap;
    }

    public static Rectangle Hairline() => new() { Height = 1, Fill = Paint.Brush("line"), HorizontalAlignment = HorizontalAlignment.Stretch };

    /** A key and its value in a sheet (.kv): a hairline above, the key muted, the value in ink. */
    public static FrameworkElement Row(string key, UIElement value, Action? open = null)
    {
        var grid = new Grid { ColumnSpacing = 12, Padding = new Thickness(0, 11, 0, 11), BorderBrush = Paint.Brush("line"), BorderThickness = new Thickness(0, 1, 0, 0) };
        grid.ColumnDefinitions.Add(new ColumnDefinition { Width = key.Length > 0 ? new GridLength(64) : new GridLength(0) });
        if (key.Length == 0) grid.ColumnSpacing = 0;
        grid.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) });
        var k = Text(key, Role.Label, "muted", wrap: true); k.FontSize = 14;
        grid.Children.Add(k);
        Grid.SetColumn((FrameworkElement)value, 1); grid.Children.Add(value);
        if (open is null) return grid;
        grid.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        var chevron = Icon(Chevron, 14, "faint"); Grid.SetColumn(chevron, 2); chevron.VerticalAlignment = VerticalAlignment.Center; grid.Children.Add(chevron);
        var tap = new Tap(Paint.Brush("paper"), Paint.Faded("surfaceSunken", .55)) { Content = grid };
        // Read aloud and found by name as what it says: its key, then the first words of its value.
        AutomationProperties.SetName(tap, string.Join(" ", new[] { key, FirstWords(value) }.Where(t => t.Length > 0)));
        tap.Click += (_, _) => open();
        return tap;
    }

    private static string FirstWords(UIElement element) => element switch
    {
        TextBlock text => text.Text,
        Panel panel => panel.Children.Select(FirstWords).FirstOrDefault(t => t.Length > 0) ?? "",
        Border border when border.Child is not null => FirstWords(border.Child),
        _ => "",
    };

    /** A text box in the tokens' clothes (.tf). */
    public static TextBox Field(string text, string placeholder, string label)
    {
        var box = new TextBox { Text = text, PlaceholderText = placeholder, FontSize = 14.5, MinHeight = Paint.Number("size", "control") };
        AutomationProperties.SetName(box, label);
        return box;
    }

    /** A search entry is a capsule with its magnifier, distinct from ordinary form fields. */
    public static FrameworkElement SearchField(TextBox box)
    {
        box.Resources["ControlCornerRadius"] = Capsule(Paint.Number("size", "control"));
        foreach (var key in new[] { "TextControlBackground", "TextControlBackgroundFocused", "TextControlBackgroundPointerOver" }) box.Resources[key] = Paint.Brush("surfaceSunken");
        box.MinHeight = Paint.Number("size", "control"); box.Padding = new Thickness(38, 8, 12, 8);
        var field = new Grid(); field.Children.Add(box);
        var glass = Icon(Magnifier, 16, "muted", 20); glass.HorizontalAlignment = HorizontalAlignment.Left; glass.Margin = new Thickness(14, 0, 0, 0); glass.IsHitTestVisible = false;
        field.Children.Add(glass); return field;
    }

    public static StackPanel Column(double spacing, params UIElement[] children)
    {
        var column = new StackPanel { Spacing = spacing };
        foreach (var child in children) column.Children.Add(child);
        return column;
    }
    public static StackPanel Line(double spacing, params UIElement[] children)
    {
        var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = spacing };
        foreach (var child in children) row.Children.Add(child);
        return row;
    }
}

/** Children in a row that wraps onto the next line when full: chips, picks. */
public partial class WrapRow : Panel
{
    public double Gap { get; set; } = 8;
    protected override Windows.Foundation.Size MeasureOverride(Windows.Foundation.Size available)
    {
        double x = 0, y = 0, line = 0, widest = 0;
        foreach (var child in Children)
        {
            child.Measure(new Windows.Foundation.Size(available.Width, double.PositiveInfinity));
            var size = child.DesiredSize;
            if (x > 0 && x + size.Width > available.Width) { y += line + Gap; x = 0; line = 0; }
            x += size.Width + Gap; line = Math.Max(line, size.Height); widest = Math.Max(widest, x - Gap);
        }
        return new(double.IsInfinity(available.Width) ? widest : Math.Min(widest, available.Width), y + line);
    }
    protected override Windows.Foundation.Size ArrangeOverride(Windows.Foundation.Size final)
    {
        double x = 0, y = 0, line = 0;
        foreach (var child in Children)
        {
            var size = child.DesiredSize;
            if (x > 0 && x + size.Width > final.Width) { y += line + Gap; x = 0; line = 0; }
            child.Arrange(new Windows.Foundation.Rect(x, y, size.Width, size.Height));
            x += size.Width + Gap; line = Math.Max(line, size.Height);
        }
        return final;
    }
}
