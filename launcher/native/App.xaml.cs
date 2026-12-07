using System.Windows;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.IO;
namespace IceVisuals.Launcher;
public partial class App : Application
{
    void Start(object sender,StartupEventArgs e)
    {
        bool test=e.Args.Contains("--self-test");
        try{
            var window=new MainWindow(test);
            MainWindow=window;
            if(test){
                IceAccount.VerifySelfTest();
                System.Threading.Tasks.Task.Run(IceAccount.Probe).GetAwaiter().GetResult();
                if(window.WindowStyle!=WindowStyle.None||System.Windows.Shell.WindowChrome.GetWindowChrome(window)==null||window.FindName("CloseButton")==null||window.FindName("Play")==null||window.FindName("SettingsPage")==null||window.Icon==null)throw new System.Exception("Missing launcher controls");
                if(e.Args.Length>1){
                    var root=(FrameworkElement)window.Content;
                    root.Measure(new Size(1280,720));root.Arrange(new Rect(0,0,1280,720));root.UpdateLayout();
                    void Capture(string path){
                        var bmp=new RenderTargetBitmap(1280,720,96,96,PixelFormats.Pbgra32);bmp.Render(root);
                        var png=new PngBitmapEncoder();png.Frames.Add(BitmapFrame.Create(bmp));using var file=File.Create(path);png.Save(file);
                    }
                    Capture(e.Args[1]);
                    window.PreviewSettings();root.Measure(new Size(1280,720));root.Arrange(new Rect(0,0,1280,720));root.UpdateLayout();
                    var ram=(System.Windows.Controls.ComboBox)window.FindName("Ram");
                    var field=(System.Windows.Controls.TextBox)window.FindName("ClientId");
                    ram.ApplyTemplate();field.ApplyTemplate();
                    if(ram.Template.FindName("PART_Popup",ram) is not System.Windows.Controls.Primitives.Popup ||
                       ram.Template.FindName("DropToggle",ram) is not System.Windows.Controls.Primitives.ToggleButton ||
                       field.Template.FindName("PART_ContentHost",field) is not System.Windows.Controls.ScrollViewer ||
                       ram.Items.Count!=7)throw new System.Exception("Rounded settings templates missing");
                    Capture(Path.Combine(Path.GetDirectoryName(e.Args[1])!,"IceVisuals-Launcher-settings.png"));
                }
                Shutdown(0);return;
            }
            window.Show();
        }catch(System.Exception ex){if(test){File.WriteAllText(Path.Combine(Path.GetTempPath(),"icevisuals-launcher-selftest.txt"),ex.ToString());Shutdown(1);}else{MessageBox.Show(ex.Message,"IceVisuals Launcher");Shutdown(1);}}
    }
}
