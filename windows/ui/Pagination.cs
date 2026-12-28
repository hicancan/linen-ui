using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Windows.Foundation;

namespace Linen.UI;

public static partial class Kit
{
    /// <summary>One-based navigation. The caller supplies the current page and handles requests to change it.</summary>
    public static Grid Pagination(int page, int pageCount, Action<int> select, string label, string previous, string next)
    {
        if (pageCount <= 1) return new Grid { Visibility = Visibility.Collapsed };
        if (page < 1 || page > pageCount) throw new ArgumentOutOfRangeException(nameof(page));

        var gap = Paint.Number("space", "xs");
        var root = new Grid { MinHeight = Paint.Number("size", "control") };
        AutomationProperties.SetName(root, label);
        var row = Line(gap);
        row.HorizontalAlignment = HorizontalAlignment.Center;
        root.Children.Add(row);
        var natural = new Size(double.PositiveInfinity, double.PositiveInfinity);

        Tap Step(bool back, bool compact)
        {
            var action = ToolAction(back ? previous : next, () => select(back ? page - 1 : page + 1),
                Icon(back ? "M10,3.5 L5.5,8 L10,12.5" : Chevron, 14), iconOnly: compact);
            action.IsEnabled = back ? page > 1 : page < pageCount;
            action.Measure(natural);
            return action;
        }

        var windows = new Dictionary<int, SelectionGroup>();
        SelectionGroup Window(int count)
        {
            if (windows.TryGetValue(count, out var cached)) return cached;
            var start = Math.Clamp(page - count / 2, 1, pageCount - count + 1);
            var options = Enumerable.Range(start, count).Select(n => new Option(n.ToString(), n.ToString())).ToArray();
            var selected = page.ToString();
            var group = TextFilter(label, options, selected, key =>
            {
                windows[count].SelectedKey = selected;
                select(int.Parse(key));
            });
            group.Measure(natural);
            return windows[count] = group;
        }

        var before = Step(true, false);
        var after = Step(false, false);
        Tap? back = null, forward = null;
        double Space(Tap step) => step.DesiredSize.Width + gap;

        // Measure the caller's actual labels. Drop the words before shortening the page window.
        root.SizeChanged += (_, e) =>
        {
            var width = e.NewSize.Width;
            var count = Math.Min(5, pageCount);
            var left = before;
            var right = after;
            if (Space(left) + Window(count).DesiredSize.Width + Space(right) > width)
            {
                left = back ??= Step(true, true);
                right = forward ??= Step(false, true);
                while (count > 1 && Space(left) + Window(count).DesiredSize.Width + Space(right) > width)
                    count = count > 3 ? 3 : 1;
            }
            var numbers = Window(count);
            if (row.Children.Contains(numbers) && row.Children.Contains(left) && row.Children.Contains(right)) return;
            row.Children.Clear();
            row.Children.Add(left);
            row.Children.Add(numbers);
            row.Children.Add(right);
        };
        return root;
    }
}
