using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;
using Windows.Foundation;

namespace Linen.UI;

/// <summary>One header, including its scope and views. Reflow never reparents the focused control.</summary>
public sealed partial class PageHeader : Panel
{
    private readonly TextBlock heading;
    private readonly TextBlock caption;
    private readonly UIElement? leading, scope, actions, navigation, toolbar, utilities;
    private static double Gap => Paint.Number("space", "m");
    private static double LineGap => Paint.Number("space", "s");

    public PageHeader(string title, string? detail = null, UIElement? scope = null, UIElement? actions = null,
        UIElement? navigation = null, UIElement? toolbar = null, UIElement? leading = null, UIElement? utilities = null)
    {
        this.leading = leading;
        this.scope = scope;
        this.actions = actions;
        this.navigation = navigation;
        this.toolbar = toolbar;
        this.utilities = utilities;
        heading = Kit.Text(title, Role.Title, wrap: true);
        AutomationProperties.SetHeadingLevel(heading, AutomationHeadingLevel.Level1);
        caption = Kit.Text("", Role.Label, "muted", wrap: true);
        Detail = detail;
        foreach (var child in new[] { leading, heading, caption, scope, actions, utilities, navigation, toolbar })
            if (child != null) Children.Add(child);
    }

    public string Title { get => heading.Text; set => heading.Text = value; }
    public string? Detail
    {
        get => caption.Text;
        set
        {
            caption.Text = value ?? "";
            caption.Visibility = string.IsNullOrEmpty(value) ? Visibility.Collapsed : Visibility.Visible;
        }
    }

    private readonly List<(UIElement?[] Items, double Y, double Height, double Baseline)> rows = [];
    private double endColumn;

    // A text picker centres its value inside its hit target. Align the ink, not the height of the button.
    private static double? Baseline(UIElement item)
    {
        var text = item as TextBlock ?? (item as Tap)?.BaselineLabel;
        return text != null && text.BaselineOffset > 0 && text.BaselineOffset <= text.DesiredSize.Height
            ? (item.DesiredSize.Height - text.DesiredSize.Height) / 2 + text.BaselineOffset : null;
    }

    protected override Size MeasureOverride(Size available)
    {
        foreach (var child in Children) child.Measure(new Size(available.Width, double.PositiveInfinity));
        rows.Clear();
        return Layout(available.Width);
    }

    protected override Size ArrangeOverride(Size final)
    {
        foreach (var (items, top, height, baseline) in rows)
        {
            double x = 0;
            for (var i = 0; i < items.Length; i++)
            {
                var item = items[i];
                if (item == null || !Shown(item)) continue;
                var size = item.DesiredSize;
                if (item == actions || item == utilities || item == toolbar)
                {
                    var inset = (item == actions || item == toolbar) ? Math.Max(0, endColumn - size.Width) / 2 : 0;
                    x = Math.Max(x, final.Width - RowWidth(items[i..]) - inset);
                }
                var remainder = item == navigation ? Math.Max(endColumn, RowWidth(items[(i + 1)..])) : 0;
                var span = item == navigation ? Math.Max(size.Width, final.Width - remainder - (remainder > 0 ? Gap : 0)) : size.Width;
                var y = Baseline(item) is { } offset ? baseline - offset : (height - size.Height) / 2;
                item.Arrange(new Rect(x, top + y, span, size.Height));
                x += span + Gap;
            }
        }
        return final;
    }

    private static bool Shown(UIElement? item) => item?.Visibility == Visibility.Visible;

    private static double RowWidth(params UIElement?[] items)
    {
        double sum = 0;
        foreach (var item in items)
            if (Shown(item)) sum += (sum > 0 ? Gap : 0) + item!.DesiredSize.Width;
        return sum;
    }

    private Size Layout(double width)
    {
        double height = 0, widest = 0;
        // Trailing controls align with the edge only if they fit. The same rows drive measure and arrange.
        void Row(params UIElement?[] items)
        {
            double rowHeight = 0, above = 0, below = 0;
            foreach (var item in items)
            {
                if (item == null || !Shown(item)) continue;
                var h = item.DesiredSize.Height;
                rowHeight = Math.Max(rowHeight, h);
                if (Baseline(item) is not { } offset) continue;
                above = Math.Max(above, offset);
                below = Math.Max(below, h - offset);
            }
            rowHeight = Math.Max(rowHeight, above + below);
            if (rowHeight == 0) return;
            if (height > 0) height += LineGap;
            widest = Math.Max(widest, RowWidth(items));
            rows.Add((items, height, rowHeight, (rowHeight + above - below) / 2));
            height += rowHeight;
        }

        void Pair(UIElement? first, UIElement? second)
        {
            if (RowWidth(first, second) <= width) Row(first, second);
            else { Row(first); Row(second); }
        }

        // A shared end column keeps tools centred over the navigation below. Drop it before wrapping content.
        endColumn = 0;
        if (Shown(actions) && Shown(toolbar) && Shown(navigation) && !Shown(utilities))
        {
            var column = Math.Max(RowWidth(actions), RowWidth(toolbar));
            var prefix = RowWidth(leading, heading, caption, scope);
            if (prefix + Gap + RowWidth(actions) > width || !Shown(scope)) prefix = RowWidth(leading, heading);
            if (Math.Max(prefix, RowWidth(navigation)) + Gap + column <= width) endColumn = column;
        }
        if (Shown(scope) && RowWidth(leading, heading, caption, scope, actions, utilities) <= width)
            Row(leading, heading, caption, scope, actions, utilities);
        else
        {
            if (RowWidth(leading, heading, actions, utilities) <= width)
                Row(leading, heading, actions, utilities);
            else if (RowWidth(leading, heading, utilities) <= width && RowWidth(scope, actions) <= width)
            {
                Row(leading, heading, utilities);
                Row(scope, actions);
                Row(caption);
                Pair(navigation, toolbar);
                return new Size(Math.Min(widest, width), height);
            }
            else
            {
                Pair(leading, heading);
                Pair(actions, utilities);
            }
            Pair(caption, scope);
        }
        Pair(navigation, toolbar);
        return new Size(Math.Min(widest, width), height);
    }
}
