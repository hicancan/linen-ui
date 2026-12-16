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
        foreach (var child in new[] { leading, heading, scope, caption, actions, utilities, navigation, toolbar })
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

    private readonly List<(UIElement?[] Items, double Y, double Height)> rows = [];

    protected override Size MeasureOverride(Size available)
    {
        foreach (var child in Children) child.Measure(new Size(available.Width, double.PositiveInfinity));
        rows.Clear();
        return Layout(available.Width);
    }

    protected override Size ArrangeOverride(Size final)
    {
        foreach (var (items, top, height) in rows)
        {
            double x = 0;
            for (var i = 0; i < items.Length; i++)
            {
                var item = items[i];
                if (item == null || !Shown(item)) continue;
                if (item == actions || item == utilities || item == toolbar)
                    x = Math.Max(x, final.Width - RowWidth(items[i..]));
                var size = item.DesiredSize;
                var remainder = item == navigation ? RowWidth(items[(i + 1)..]) : 0;
                var span = item == navigation ? Math.Max(size.Width, final.Width - remainder - (remainder > 0 ? Gap : 0)) : size.Width;
                item.Arrange(new Rect(x, top + (height - size.Height) / 2, span, size.Height));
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
            double rowHeight = 0;
            foreach (var item in items)
                if (Shown(item)) rowHeight = Math.Max(rowHeight, item!.DesiredSize.Height);
            if (rowHeight == 0) return;
            if (height > 0) height += LineGap;
            widest = Math.Max(widest, RowWidth(items));
            rows.Add((items, height, rowHeight));
            height += rowHeight;
        }

        void Pair(UIElement? first, UIElement? second)
        {
            if (RowWidth(first, second) <= width) Row(first, second);
            else { Row(first); Row(second); }
        }

        if (Shown(scope) && RowWidth(leading, heading, scope, caption, actions, utilities) <= width)
            Row(leading, heading, scope, caption, actions, utilities);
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
            Pair(scope, caption);
        }
        Pair(navigation, toolbar);
        return new Size(Math.Min(widest, width), height);
    }
}
