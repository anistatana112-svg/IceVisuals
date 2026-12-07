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
                if(window.FindName("Play")==null||window.FindName("SettingsPage")==null||window.Icon==null)throw new System.Exception("Missing launcher controls");
                if(e.Args.Length>1){
                    var root=(FrameworkElement)window.Content;
                    root.Measure(new Size(1280,720));root.Arrange(new Rect(0,0,1280,720));root.UpdateLayout();
                    var bmp=new RenderTargetBitmap(1280,720,96,96,PixelFormats.Pbgra32);bmp.Render(root);
                    var png=new PngBitmapEncoder();png.Frames.Add(BitmapFrame.Create(bmp));using var file=File.Create(e.Args[1]);png.Save(file);
                }
                Shutdown(0);return;
            }
            window.Show();
        }catch(System.Exception ex){if(test){File.WriteAllText(Path.Combine(Path.GetTempPath(),"icevisuals-launcher-selftest.txt"),ex.ToString());Shutdown(1);}else{MessageBox.Show(ex.Message,"IceVisuals Launcher");Shutdown(1);}}
    }
}
