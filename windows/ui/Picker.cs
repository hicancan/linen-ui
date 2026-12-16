using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Windows.System;

namespace Linen.UI;

public static partial class Kit
{
    // A value and its arrow share a single hit target. Only the value may shrink.
    private static Tap PickerButton(string label, bool field, out TextBlock value, FrameworkElement? leading = null)
    {
        var face = new Grid { ColumnSpacing = 6, VerticalAlignment = VerticalAlignment.Center };
        if (leading != null)
        {
            face.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
            face.Children.Add(leading);
        }
        value = Text("", Role.Label, wrap: field);
        Grid.SetColumn(value, face.ColumnDefinitions.Count);
        face.ColumnDefinitions.Add(new ColumnDefinition());
        face.Children.Add(value);
        var arrow = Icon("M3.5,6 L8,10.5 L12.5,6", 14, "muted");
        Grid.SetColumn(arrow, face.ColumnDefinitions.Count);
        face.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        face.Children.Add(arrow);
        var trigger = new Tap(Paint.Clear, Paint.Brush("surfaceSunken"))
        {
            BaselineLabel = field ? null : value,
            Content = face, MinHeight = Paint.Number("size", "control"), HorizontalAlignment = HorizontalAlignment.Left,
            VerticalAlignment = VerticalAlignment.Center, CornerRadius = new CornerRadius(Paint.Number("radius", "tile")),
            Padding = field ? new Thickness(10, 6, 10, 6) : new Thickness(4, 2, 4, 2),
            BorderThickness = new Thickness(field ? 1 : 0), BorderBrush = Paint.Brush("line")
        };
        AutomationProperties.SetName(trigger, label);
        return trigger;
    }

    /// <summary>A labelled field for a long list. The caller hosts the search in the current form's navigation stack.</summary>
    public static Tap SelectionField(string label, IReadOnlyList<Option> options, string chosen, Action<string> pick,
        Action<OptionList> show, string filterLabel, string emptyMessage)
    {
        var trigger = PickerButton(label, true, out var value);
        void Display(string key)
        {
            chosen = key;
            value.Text = options.Single(o => o.Key == key).Label;
            AutomationProperties.SetHelpText(trigger, value.Text);
        }
        Display(chosen);
        trigger.Click += (_, _) => show(new OptionList(label, options, chosen, key =>
        {
            Display(key);
            pick(key);
        }, filterLabel, emptyMessage));
        return trigger;
    }

    /// <summary>One-line scope or toolbar menu. Notes, reasons and actions live inside the popup.</summary>
    public static Tap TextPicker(string label, IReadOnlyList<Option> options, string? chosen, Action<string> pick,
        (string Label, Action Invoke)? command = null, (string Label, string Empty)? search = null,
        FlyoutPlacementMode placement = FlyoutPlacementMode.BottomEdgeAlignedLeft, string? placeholder = null,
        string prefix = "", FrameworkElement? leading = null)
    {
        Option.Validate(options);
        if (chosen == null && search == null) throw new ArgumentException("Choose an option for the menu.", nameof(chosen));
        var trigger = PickerButton(label, false, out var value, leading);
        void Display(string? key)
        {
            chosen = key;
            var item = key == null ? null : options.Single(o => o.Key == key);
            value.Text = prefix + (item?.Label ?? placeholder ?? label);
            AutomationProperties.SetName(trigger, $"{label}，{value.Text}");
            ToolTipService.SetToolTip(trigger, value.Text);
        }
        Display(chosen);
        var menu = new Flyout { Placement = placement };
        void Open()
        {
            if (menu.IsOpen) return;
            void Select(string key)
            {
                menu.Hide();
                if (key == chosen) return;
                Display(key);
                pick(key);
            }
            var panel = Column(Paint.Number("space", "s"));
            panel.MaxWidth = Math.Clamp(trigger.XamlRoot.Size.Width - 64, 120, 340);
            panel.MinWidth = Math.Min(panel.MaxWidth, search != null ? 320 : 160);
            if (search is { } query)
                panel.Children.Add(new OptionList(label, options, chosen, Select, query.Label, query.Empty));
            else
                panel.Children.Add(new SelectionGroup(label, options, chosen!, Select, SelectionStyle.Menu, 0, null));
            if (command is { } action)
            {
                panel.Children.Add(Hairline());
                panel.Children.Add(TextAction(action.Label, () => { menu.Hide(); action.Invoke(); }, colour: "ink"));
            }
            menu.Content = panel;
            menu.ShowAt(trigger);
        }
        menu.Opened += (_, _) =>
        {
            if (menu.Content is not StackPanel content) return;
            if (content.Children[0] is OptionList list) list.Filter.Focus(FocusState.Programmatic);
            else if (content.Children[0] is SelectionGroup group) group.FocusSelection(FocusState.Programmatic);
        };
        trigger.Click += (_, _) => Open();
        trigger.KeyDown += (_, e) =>
        {
            if (e.Key is not (VirtualKey.Down or VirtualKey.Up)) return;
            e.Handled = true;
            Open();
        };
        return trigger;
    }
}
