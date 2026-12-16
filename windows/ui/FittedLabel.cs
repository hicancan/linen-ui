using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Shapes;
using Windows.Foundation;

namespace Linen.UI;

/// <summary>A label in a fixed slot. Drop the detail before reducing the title to one line.
/// A marker can stand alone when even one line would clip. The parent owns the accessible name.</summary>
public sealed partial class FittedLabel : Panel
{
    private readonly TextBlock title;
    private readonly TextBlock? detail, line;
    private readonly Ellipse? marker;
    private readonly bool inline;
    private static double Gap => Paint.Number("space", "xs");

    public FittedLabel(TextBlock title, TextBlock? detail, bool inline = false, Brush? signal = null)
    {
        this.title = title;
        this.detail = detail;
        this.inline = inline;
        Children.Add(title);
        if (detail != null) Children.Add(detail);
        if (signal == null) return;
        line = new TextBlock
        {
            Text = title.Text, FontSize = title.FontSize, FontWeight = title.FontWeight, TextAlignment = title.TextAlignment,
            TextDecorations = title.TextDecorations, Foreground = title.Foreground, TextTrimming = TextTrimming.CharacterEllipsis
        };
        marker = new Ellipse { Fill = signal };
        Children.Add(line);
        Children.Add(marker);
    }

    private bool compact;
    public bool Compact
    {
        get => compact;
        set
        {
            if (value == compact || line == null) return;
            compact = value;
            title.Visibility = compact ? Visibility.Collapsed : Visibility.Visible;
            if (detail != null) detail.Visibility = title.Visibility;
            line.Foreground = compact ? Paint.Brush("muted") : title.Foreground;
            InvalidateMeasure();
        }
    }

    protected override Size MeasureOverride(Size available)
    {
        var natural = new Size(double.PositiveInfinity, double.PositiveInfinity);
        var text = inline ? natural : new Size(available.Width, natural.Height);
        title.Measure(text);
        detail?.Measure(text);
        if (line != null)
        {
            if (line.Text != title.Text) line.Text = title.Text;
            line.Measure(natural);
        }
        marker?.Measure(available);
        var a = compact ? line!.DesiredSize : title.DesiredSize;
        var b = detail?.DesiredSize ?? default;
        var pair = inline && detail != null && a.Width + Gap + b.Width <= available.Width;
        var w = pair ? a.Width + Gap + b.Width : Math.Max(a.Width, b.Width);
        var h = pair ? Math.Max(a.Height, b.Height) : a.Height + b.Height;
        return new(double.IsFinite(available.Width) ? available.Width : w, Math.Min(available.Height, h));
    }

    protected override Size ArrangeOverride(Size final)
    {
        var a = title.DesiredSize;
        var b = detail?.DesiredSize ?? default;
        Rect main = default, note = default, shortened = default, dot = default;
        if (!compact && inline && detail != null && a.Width + Gap + b.Width <= final.Width && Math.Max(a.Height, b.Height) <= final.Height)
        {
            var x = (final.Width - a.Width - Gap - b.Width) / 2;
            main = new(x, (final.Height - a.Height) / 2, a.Width, a.Height);
            note = new(x + a.Width + Gap, (final.Height - b.Height) / 2, b.Width, b.Height);
        }
        else if (line != null && (compact || a.Height > final.Height))
        {
            var size = line.DesiredSize;
            var diameter = Math.Min(6, Math.Min(final.Width, final.Height));
            // In a centred slot the label and marker are alternatives. Leading labels
            // may keep their status dot without moving a shared centre line.
            var showDot = size.Height > final.Height || compact && (title.TextAlignment == TextAlignment.Left || size.Width > final.Width);
            var room = Math.Max(0, final.Width - (showDot ? diameter + Gap : 0));
            var w = size.Height > final.Height || (showDot && size.Width > room) ? 0 : Math.Min(size.Width, room);
            var used = w + (showDot ? diameter + (w > 0 ? Gap : 0) : 0);
            var x = title.TextAlignment == TextAlignment.Left ? 0 : (final.Width - used) / 2;
            if (showDot) dot = new(x, (final.Height - diameter) / 2, diameter, diameter);
            if (w > 0) shortened = new(x + used - w, (final.Height - size.Height) / 2, w, size.Height);
        }
        else
        {
            var h = a.Height + b.Height <= final.Height && b.Width <= final.Width ? b.Height : 0;
            var y = Math.Max(0, (final.Height - a.Height - h) / 2);
            main = new(0, y, final.Width, Math.Min(a.Height, final.Height));
            if (h > 0) note = new(0, y + a.Height, final.Width, h);
        }
        title.Arrange(main);
        detail?.Arrange(note);
        line?.Arrange(shortened);
        marker?.Arrange(dot);
        return final;
    }
}
