using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Windows.Foundation;

namespace Linen.UI;

/// <summary>Measure lines once. Rounding a child's arranged width to screen pixels cannot add an unmeasured row.</summary>
public partial class WrapRow : Panel
{
    public double Gap { get; set; } = 8;
    public double? RowGap { get; set; }
    public bool EqualHeight { get; set; }
    private readonly List<(UIElement Item, double X, double Y, double Height)> slots = [];

    protected override Size MeasureOverride(Size available)
    {
        slots.Clear();
        double x = 0, y = 0, h = 0, widest = 0;
        int first = 0;
        void Finish()
        {
            for (int i = first; i < slots.Count; i++)
            {
                var (item, left, _, height) = slots[i];
                slots[i] = (item, left, y + (EqualHeight ? 0 : (h - height) / 2), EqualHeight ? h : height);
            }
            first = slots.Count;
            widest = Math.Max(widest, x);
        }
        foreach (var item in Children)
        {
            if (item.Visibility == Visibility.Collapsed) continue;
            item.Measure(new Size(available.Width, double.PositiveInfinity));
            var size = item.DesiredSize;
            if (x > 0 && x + Gap + size.Width > available.Width)
            {
                Finish();
                y += h + (RowGap ?? Gap);
                x = h = 0;
            }
            if (x > 0) x += Gap;
            slots.Add((item, x, y, size.Height));
            x += size.Width;
            h = Math.Max(h, size.Height);
        }
        Finish();
        return new Size(Math.Min(available.Width, widest), y + h);
    }

    protected override Size ArrangeOverride(Size final)
    {
        foreach (var (item, x, y, height) in slots)
            item.Arrange(new Rect(x, y, item.DesiredSize.Width, height));
        return final;
    }
}
