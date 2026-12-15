using Microsoft.UI.Text;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Shapes;

namespace Linen.UI;

/** A native toggle exposes its checked state to keyboard users and automation. */
public sealed partial class SelectionButton : ToggleButton
{
    private readonly TextBlock text;
    private readonly Rectangle? indicator;
    public SelectionButton(string label, bool tab)
    {
        UseSystemFocusVisuals = true;
        MinWidth = tab ? 32 : 44;
        MinHeight = tab ? Paint.Number("size", "control") : Paint.Number("size", "search");
        Padding = new Thickness(tab ? 2 : 12, 0, tab ? 2 : 12, 0);
        CornerRadius = new CornerRadius(tab ? 0 : Paint.Number("radius", "control") - 2);
        HorizontalContentAlignment = HorizontalAlignment.Stretch;
        VerticalContentAlignment = VerticalAlignment.Stretch;
        BorderThickness = new Thickness(0);
        BorderBrush = Paint.Clear;
        var cell = new Grid();
        text = Kit.Text(label, Role.Label);
        text.FontSize = tab ? 14 : 13;
        text.HorizontalAlignment = HorizontalAlignment.Center;
        text.VerticalAlignment = VerticalAlignment.Center;
        cell.Children.Add(text);
        if (tab)
        {
            indicator = new Rectangle { Height = 2, Fill = Paint.Brush("brand"), VerticalAlignment = VerticalAlignment.Bottom };
            cell.Children.Add(indicator);
        }
        Content = cell;
        ProtectedCursor = Microsoft.UI.Input.InputSystemCursor.Create(Microsoft.UI.Input.InputSystemCursorShape.Hand);
        AutomationProperties.SetName(this, label);
        RegisterPropertyChangedCallback(IsPressedProperty, (_, _) => Opacity = IsPressed ? .78 : 1);
    }

    internal void Select(bool selected)
    {
        IsTabStop = selected;
        IsChecked = selected;
        Background = selected && indicator is null ? Paint.Brush("paper") : Paint.Clear;
        text.Foreground = Paint.Brush(!selected ? "muted" : indicator is null ? "ink" : "brand");
        text.FontWeight = selected ? FontWeights.SemiBold : FontWeights.Normal;
        if (indicator is not null) indicator.Visibility = selected ? Visibility.Visible : Visibility.Collapsed;
    }
}
