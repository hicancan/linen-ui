using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace Linen.UI;

public static partial class Kit
{
    public static FrameworkElement Heading(string title, string? detail = null, FrameworkElement? action = null)
    {
        var grid = new Grid { ColumnSpacing = Paint.Number("space", "m") };
        grid.ColumnDefinitions.Add(new ColumnDefinition());
        grid.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        var heading = Text(title, Role.Title, wrap: true);
        AutomationProperties.SetHeadingLevel(heading, AutomationHeadingLevel.Level1);
        grid.Children.Add(string.IsNullOrEmpty(detail) ? heading : Column(2, heading, Text(detail, Role.Label, "muted", wrap: true)));
        if (action is not null)
        {
            action.VerticalAlignment = VerticalAlignment.Center;
            Grid.SetColumn(action, 1);
            grid.Children.Add(action);
        }
        return grid;
    }

    public static TextBlock Notice(string message, string color = "muted")
    {
        var text = Text(message, Role.Label, color, wrap: true);
        AutomationProperties.SetLiveSetting(text, AutomationLiveSetting.Polite);
        return text;
    }

    public static async Task<bool> Confirm(XamlRoot root, string title, string message, string accept, string cancel, bool destructive = false)
    {
        var dialog = new ContentDialog
        {
            XamlRoot = root, Title = title, Content = Text(message, wrap: true), PrimaryButtonText = accept,
            CloseButtonText = cancel, DefaultButton = destructive ? ContentDialogButton.Close : ContentDialogButton.Primary,
            RequestedTheme = Paint.Dark ? ElementTheme.Dark : ElementTheme.Light,
        };
        return await dialog.ShowAsync() == ContentDialogResult.Primary;
    }
}
