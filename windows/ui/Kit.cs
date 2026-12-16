using Microsoft.UI.Text;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Documents;
using TextDecorations = Windows.UI.Text.TextDecorations;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Markup;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Shapes;

namespace Linen.UI;

public enum Role { Title, Heading, Body, Label, Caption }

/** A pressable surface: a button with no look of its own, which takes the look it is given and lightens under the pointer. */
public partial class Tap : Button
{
    internal TextBlock? BaselineLabel { get; init; }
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
        // Preserve label contrast on solid brand actions. Show pressure on the inner edge.
        RegisterPropertyChangedCallback(IsPressedProperty, (_, _) => Feedback());
        IsEnabledChanged += (_, _) => Feedback();
    }
    /** The ground at rest and under the pointer, changed when the thing it shows changes (chosen, open). */
    public void Ground(Brush rest, Brush? hover = null) { this.rest = rest; this.hover = hover; Shade(); }
    private void Feedback()
    {
        bool solid = ReferenceEquals(rest, Paint.Brush("brand"));
        if (solid && BorderThickness.Left > 0) BorderBrush = IsPressed ? Paint.Brush("onBrand") : rest;
        Opacity = !IsEnabled ? .52 : IsPressed && !solid ? .82 : 1;
    }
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
            TextTrimming = wrap ? TextTrimming.None : TextTrimming.CharacterEllipsis,
            TextWrapping = wrap ? TextWrapping.Wrap : TextWrapping.NoWrap,
            FontWeight = bold || role is Role.Title or Role.Heading ? FontWeights.SemiBold : FontWeights.Normal,
        };
        if (role == Role.Title) block.CharacterSpacing = -15;
        Typography.SetNumeralAlignment(block, FontNumeralAlignment.Tabular);
        return block;
    }

    private static readonly Lazy<System.Text.Json.JsonElement> LineIcons = new(() => Paint.Resource("icons"));

    /// <summary>Decorative icon from the shared 24-unit stroke set. Name the containing action.</summary>
    public static FrameworkElement LineIcon(string name, double size = 18, string colour = "muted")
    {
        if (!LineIcons.Value.TryGetProperty(name, out var path) || string.IsNullOrWhiteSpace(path.GetString()))
            throw new ArgumentException($"Unknown Linen icon '{name}'.", nameof(name));
        return Icon(path.GetString()!, size, colour, box: 24, stroke: 1.7);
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
        var icon = new Viewbox { Width = size, Height = size, Child = canvas, IsHitTestVisible = false, VerticalAlignment = VerticalAlignment.Center };
        AutomationProperties.SetAccessibilityView(icon, AccessibilityView.Raw);
        return icon;
    }

    /** A discrete operation on content, distinct from tools for navigating or adjusting the view. */
    public static Tap Button(string label, Action act, string? icon = null, double iconBox = 16, bool iconOnly = false) =>
        Command(label, act, icon == null ? null : Icon(icon, 14, box: iconBox), iconOnly, outlined: true);

    /** A quiet toolbar target. The hover surface and focus ring occupy the entire control. */
    public static Tap ToolAction(string label, Action act, FrameworkElement? icon = null, bool iconOnly = false) =>
        Command(label, act, icon, iconOnly, outlined: false);

    private static Tap Command(string label, Action act, FrameworkElement? icon, bool iconOnly, bool outlined)
    {
        var row = new WrapRow { Gap = Paint.Number("space", "xs"), HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        if (icon != null) row.Children.Add(icon);
        if (!iconOnly) row.Children.Add(Text(label, Role.Label, wrap: true));
        var size = Paint.Number("size", "control");
        var inset = iconOnly ? 0 : outlined ? 10 : Paint.Number("space", "s");
        var tap = new Tap(outlined ? Paint.Brush("paper") : Paint.Clear, Paint.Brush("surfaceSunken"))
        {
            Content = row, MinHeight = size, MinWidth = size, Padding = new Thickness(inset, 0, inset, 0),
            CornerRadius = outlined ? Capsule(size) : new CornerRadius(Paint.Number("radius", "tile")),
        };
        if (outlined) { tap.BorderBrush = Paint.Brush("line"); tap.BorderThickness = new Thickness(1); }
        if (iconOnly) ToolTipService.SetToolTip(tap, label);
        AutomationProperties.SetName(tap, label);
        tap.Click += (_, _) => act();
        return tap;
    }

    /** Keep both steps within reach, allowing only the central value to wrap. */
    public static Grid Stepper(string previous, Action back, FrameworkElement value, string next, Action forward)
    {
        var row = new Grid { VerticalAlignment = VerticalAlignment.Center };
        row.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        row.ColumnDefinitions.Add(new ColumnDefinition());
        row.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        var before = ToolAction(previous, back, Icon("M10,3.5 L5.5,8 L10,12.5", 14), iconOnly: true);
        var after = ToolAction(next, forward, Icon(Chevron, 14), iconOnly: true);
        value.VerticalAlignment = VerticalAlignment.Center;
        Grid.SetColumn(value, 1);
        Grid.SetColumn(after, 2);
        row.Children.Add(before);
        row.Children.Add(value);
        row.Children.Add(after);
        return row;
    }

    /** The primary action of a page or sheet: the shared control height, brand when it is the one to press. */
    public static Tap Action(string label, Action act, bool go = false, string colour = "ink")
    {
        var words = Text(label, Role.Label, go ? "onBrand" : colour, bold: true, wrap: true);
        words.HorizontalAlignment = HorizontalAlignment.Center; words.VerticalAlignment = VerticalAlignment.Center; words.FontSize = 14;
        var tap = new Tap(go ? Paint.Brush("brand") : Paint.Brush("paper"), go ? Paint.Mix("brand.hover", dark => Paint.Blend(Paint.Of("brand", dark), Paint.Of("ink", dark), .92)) : Paint.Brush("surfaceSunken"))
        {
            Content = words, MinHeight = Paint.Number("size", "control"), Padding = new Thickness(16, 0, 16, 0), CornerRadius = go ? Capsule(Paint.Number("size", "control")) : new CornerRadius(Paint.Number("radius", "control")),
            BorderBrush = go ? Paint.Brush("brand") : Paint.Brush("line"), BorderThickness = new Thickness(1),
        };
        AutomationProperties.SetName(tap, label);
        tap.Click += (_, _) => act();
        return tap;
    }

    /** A secondary text action, with an optional small icon and a normal keyboard/pointer target. */
    public static Tap TextAction(string label, Action act, string? icon = null, string colour = "brand")
    {
        var words = Text(label, Role.Label, colour, wrap: true); words.FontSize = 14;
        var row = new WrapRow { Gap = Paint.Number("space", "xs") };
        if (icon != null) row.Children.Add(Icon(icon, 14, colour));
        row.Children.Add(words); row.VerticalAlignment = VerticalAlignment.Center;
        var tap = new Tap(Paint.Clear, Paint.Brush("surfaceSunken")) { Content = row, MinHeight = Paint.Number("size", "control"), Padding = new Thickness(0, 4, 0, 4), CornerRadius = Capsule(Paint.Number("size", "control")), HorizontalAlignment = HorizontalAlignment.Left };
        AutomationProperties.SetName(tap, label); tap.Click += (_, _) => act(); return tap;
    }

    /** A compact toggle or quick action. Reserve solid brand for the primary action. */
    public static Tap Pick(string label, bool on, Action act, double height = 32)
    {
        var words = Text(label, Role.Label, on ? "onBrandContainer" : "ink", bold: on, wrap: true);
        words.HorizontalAlignment = HorizontalAlignment.Center; words.VerticalAlignment = VerticalAlignment.Center; words.FontSize = 13;
        var tap = new Tap(on ? Paint.Brush("brandContainer") : Paint.Brush("paper"), on ? null : Paint.Brush("surfaceSunken"))
        {
            Content = words, MinHeight = height, Padding = new Thickness(12, 0, 12, 0), CornerRadius = Capsule(height),
            BorderBrush = on ? Paint.Faded("brand", .55) : Paint.Brush("line"), BorderThickness = new Thickness(1),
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
