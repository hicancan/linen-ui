using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace Linen.UI;

/// <summary>Labels any native editor, including date, password and selection controls.
/// Applications supply validation results and decide when to move focus.</summary>
public sealed partial class FormField : StackPanel
{
    private readonly TextBlock hint = Kit.Text("", Role.Caption, "muted", wrap: true);
    private readonly TextBlock error = Kit.Text("", Role.Label, "danger", wrap: true);
    public Control Editor { get; }

    public FormField(string label, Control editor, string? help = null)
    {
        Editor = editor;
        Spacing = Paint.Number("space", "xs");
        var title = Kit.Text(label, Role.Label, wrap: true);
        AutomationProperties.SetLabeledBy(editor, title);
        AutomationProperties.SetName(editor, label);
        AutomationProperties.SetLiveSetting(error, AutomationLiveSetting.Polite);
        Children.Add(title);
        Children.Add(editor);
        Children.Add(hint);
        Children.Add(error);
        Help = help;
        Error = null;
    }

    public string? Help
    {
        get => hint.Text;
        set
        {
            hint.Text = value ?? "";
            hint.Visibility = string.IsNullOrWhiteSpace(value) ? Visibility.Collapsed : Visibility.Visible;
            Describe();
        }
    }

    public string? Error
    {
        get => error.Text;
        set
        {
            var updated = error.Text != (value ?? "");
            error.Text = value ?? "";
            bool invalid = !string.IsNullOrWhiteSpace(value);
            error.Visibility = invalid ? Visibility.Visible : Visibility.Collapsed;
            AutomationProperties.SetIsDataValidForForm(Editor, !invalid);
            Describe();
            if (updated && invalid) Kit.Announce(error);
        }
    }

    private void Describe() => AutomationProperties.SetHelpText(Editor,
        string.Join(" ", new[] { error.Text, hint.Text }.Where(t => !string.IsNullOrWhiteSpace(t))));
}

public static partial class Kit
{
    internal static void Announce(FrameworkElement text)
    {
        if (text.IsLoaded && AutomationPeer.ListenerExists(AutomationEvents.LiveRegionChanged))
            FrameworkElementAutomationPeer.CreatePeerForElement(text)?.RaiseAutomationEvent(AutomationEvents.LiveRegionChanged);
    }
}

public enum MessageKind { Information, Empty, Success, Warning, Error, Progress }

/// <summary>Inline feedback. Changing a message never rebuilds the editor or takes focus.</summary>
public sealed partial class StatusView : StackPanel
{
    private readonly TextBlock words = Kit.Notice("");
    private readonly ProgressBar progress = new() { Maximum = 1, Visibility = Visibility.Collapsed };

    public StatusView()
    {
        Spacing = Paint.Number("space", "s");
        Children.Add(words);
        Children.Add(progress);
        Visibility = Visibility.Collapsed;
    }

    public void Show(MessageKind kind, string message, string? actionLabel = null, Action? action = null, double? fraction = null)
    {
        if (string.IsNullOrWhiteSpace(actionLabel) != (action is null))
            throw new ArgumentException("An action requires its label.", nameof(actionLabel));
        var changed = message != words.Text || Visibility == Visibility.Collapsed;
        Visibility = Visibility.Visible;
        words.Text = message;
        words.Foreground = Paint.Brush(kind switch
        {
            MessageKind.Warning => "warning", MessageKind.Error => "danger", MessageKind.Success => "success", _ => "muted"
        });
        bool busy = kind == MessageKind.Progress;
        progress.Visibility = busy ? Visibility.Visible : Visibility.Collapsed;
        progress.IsIndeterminate = busy && !fraction.HasValue;
        if (busy)
        {
            AutomationProperties.SetName(progress, message);
            if (fraction.HasValue) progress.Value = Math.Clamp(fraction.Value, 0, 1);
        }
        if (Children.Count > 2) Children.RemoveAt(2);
        if (action != null) Children.Add(Kit.TextAction(actionLabel!, action));
        if (changed) Kit.Announce(words);
    }

    public void Clear()
    {
        Visibility = Visibility.Collapsed;
        progress.IsIndeterminate = false;
        if (Children.Count > 2) Children.RemoveAt(2);
    }
}
