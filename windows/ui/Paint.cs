using System.Text.Json;
using Microsoft.UI.Xaml.Media;
using Windows.UI;

namespace Linen.UI;

public static class Paint
{
    private static readonly JsonElement Root = Resource("values");
    private static JsonElement overlay;
    internal static JsonElement Resource(string name)
    {
        using var source = typeof(Paint).Assembly.GetManifestResourceStream($"Linen.{name}.json")
            ?? throw new InvalidOperationException($"Missing Linen.{name}.json resource.");
        using var document = JsonDocument.Parse(source);
        return document.RootElement.Clone();
    }

    /** The app supplies additional names and brand colours before constructing any visual. */
    public static void Configure(JsonElement colors)
    {
        overlay = colors.Clone();
        Update();
    }
    private static readonly Dictionary<string, SolidColorBrush> Named = new();
    private static readonly Dictionary<string, SolidColorBrush> Mixed = new();
    private static readonly Dictionary<string, Func<bool, Color>> Mixes = new();
    public static bool Dark { get; private set; }
    public static event Action? Turned;

    public static Color Of(string name, bool dark)
    {
        var scheme = dark ? "dark" : "light";
        var token = overlay.ValueKind == JsonValueKind.Object
            && overlay.TryGetProperty(scheme, out var overrides)
            && overrides.TryGetProperty(name, out var extra)
                ? extra : Root.GetProperty("color").GetProperty(scheme).GetProperty(name);
        return Parse(token.GetString()!);
    }
    public static double Number(params string[] path) { var at = Root; foreach (var key in path) at = at.GetProperty(key); return at.GetDouble(); }

    /** The brush of one colour token: ink, muted, faint, paper, surface, line, brand … */
    public static SolidColorBrush Brush(string name)
    {
        if (!Named.TryGetValue(name, out var brush)) Named[name] = brush = new SolidColorBrush(Of(name, Dark));
        return brush;
    }
    /** A colour made from tokens, as the web's color-mix: kept, and remade when the theme turns. */
    public static SolidColorBrush Mix(string key, Func<bool, Color> make)
    {
        if (!Mixed.TryGetValue(key, out var brush)) { Mixes[key] = make; Mixed[key] = brush = new SolidColorBrush(make(Dark)); }
        return brush;
    }
    /** One token faded towards the paper: color-mix(in srgb, token keep%, paper). */
    public static SolidColorBrush Faded(string name, double keep) => Mix($"{name}@{keep}", dark => Blend(Of(name, dark), Of("paper", dark), keep));
    public static SolidColorBrush Clear { get; } = new(Color.FromArgb(0, 0, 0, 0));

    public static void Turn(bool dark)
    {
        if (dark == Dark && Named.Count > 0) return;
        Dark = dark;
        Update();
        Turned?.Invoke();
    }

    private static void Update()
    {
        var dark = Dark;
        foreach (var (name, brush) in Named) brush.Color = Of(name, dark);
        foreach (var (key, brush) in Mixed) brush.Color = Mixes[key](dark);
    }

    public static Color Blend(Color a, Color b, double keep) => Color.FromArgb(
        (byte)Math.Round(a.A * keep + b.A * (1 - keep)), (byte)Math.Round(a.R * keep + b.R * (1 - keep)),
        (byte)Math.Round(a.G * keep + b.G * (1 - keep)), (byte)Math.Round(a.B * keep + b.B * (1 - keep)));
    public static Color Alpha(Color c, double alpha) => Color.FromArgb((byte)Math.Round(255 * alpha), c.R, c.G, c.B);
    public static Color Parse(string hex)
    {
        var h = hex.TrimStart('#');
        byte at(int i) => Convert.ToByte(h.Substring(i, 2), 16);
        return h.Length == 8 ? Color.FromArgb(at(6), at(0), at(2), at(4)) : Color.FromArgb(255, at(0), at(2), at(4));
    }
}
