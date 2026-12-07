using System.Diagnostics;
using System.IO;
using System.Text.Json;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.Threading;
namespace IceVisuals.Launcher;
public partial class MainWindow : Window
{
    sealed record Preferences(int Ram=4096,string ClientId="",bool English=false);
    Preferences prefs=new();
    Player? player;
    IceAccount.Profile? iceProfile;
    bool accountBusy;
    CancellationTokenSource? operation;
    Process? gameProcess;
    string latest="",installed="";
    bool eng;
    int? onlineCount;
    bool onlinePending;
    readonly System.Windows.Threading.DispatcherTimer onlineTimer=new(){Interval=TimeSpan.FromMinutes(1)};
    readonly string settingsFile=Path.Combine(Installer.Root,"launcher-settings.json");
    public MainWindow(bool preview=false)
    {
        InitializeComponent();StateChanged+=(_,_)=>UpdateChrome();UpdateChrome();
        try{if(!preview&&File.Exists(settingsFile))prefs=JsonSerializer.Deserialize<Preferences>(File.ReadAllBytes(settingsFile))??new();}catch{}
        eng=prefs.English;ClientId.Text=prefs.ClientId;LocalPath.Text=Installer.Game;
        foreach(ComboBoxItem i in Ram.Items)if(i.Tag?.ToString()==prefs.Ram.ToString())Ram.SelectedItem=i;
        installed=preview?"":Installer.Installed();if(preview)latest="1.2.9";UpdateText();
        if(!preview){LoadSkin();Loaded+=async(_,_)=>{onlineTimer.Tick+=async(_,_)=>await RefreshOnline();onlineTimer.Start();await Task.WhenAll(RestoreIce(),Refresh(),RefreshOnline());};Closed+=(_,_)=>onlineTimer.Stop();}
        Closing+=(_,e)=>{if(operation!=null){if(MessageBox.Show(T("Отменить текущую операцию и закрыть лаунчер?","Cancel the current operation and close?"),"IceVisuals",MessageBoxButton.YesNo)!=MessageBoxResult.Yes){e.Cancel=true;return;}operation.Cancel();}};
    }
    void MinimizeClick(object sender,RoutedEventArgs e)=>SystemCommands.MinimizeWindow(this);
    void MaximizeClick(object sender,RoutedEventArgs e){if(WindowState==WindowState.Maximized)SystemCommands.RestoreWindow(this);else SystemCommands.MaximizeWindow(this);}
    void CloseClick(object sender,RoutedEventArgs e)=>Close();
    void UpdateChrome(){MaximizeButton.Content=WindowState==WindowState.Maximized?"\uE923":"\uE922";MaximizeButton.ToolTip=WindowState==WindowState.Maximized?T("Восстановить","Restore"):T("Развернуть","Maximize");MinimizeButton.ToolTip=T("Свернуть","Minimize");CloseButton.ToolTip=T("Закрыть","Close");}
    string T(string ru,string en)=>eng?en:ru;
    static void Open(string target){Process.Start(new ProcessStartInfo(target){UseShellExecute=true});}
    int Memory=>int.TryParse((Ram.SelectedItem as ComboBoxItem)?.Tag?.ToString(),out int r)?Math.Clamp(r,2048,16384):4096;
    void SavePrefs(){prefs=new(Memory,ClientId.Text.Trim(),eng);Installer.Atomic(settingsFile,JsonSerializer.SerializeToUtf8Bytes(prefs));}
    void UpdateText()
    {
        LanguageButton.Content=eng?"EN":"RU";MenuLabel.Text=T("МЕНЮ","MENU");HomeNav.Content=T("⌂   Главная","⌂   Home");InstallNav.Content=T("▣   Установки","▣   Installations");SkinNav.Content=T("◉   Скины","◉   Skins");SettingsNav.Content=T("⚙   Настройки","⚙   Settings");Website.Content=T("↗   Сайт IceVisuals","↗   IceVisuals website");
        ProfileName.Text=iceProfile?.Nick??T("Войти в IceVisuals","Sign in to IceVisuals");ProfileHint.Text=iceProfile==null?T("Аккаунт сайта","Website account"):(iceProfile.PlusExpires>DateTimeOffset.UtcNow.ToUnixTimeSeconds()?"❄ PLUS":"FREE");
        Season.Text=T("  /  ЗИМНИЙ СЕЗОН","  /  WINTER SEASON");Hero.Text=T("Зимний мир ждёт","Winter awaits");Subtitle.Text=T("Твои визуалы. Твоя игра. Открой Minecraft по-новому.","Your visuals. Your game. Experience Minecraft anew.");
        Play.Content=T("▶   Играть","▶   Play");Cancel.Content=T("Отмена","Cancel");ProgressText.Text=T("Готов к запуску","Ready to launch");
        NewsHead.Text=T("НОВОСТИ","NEWS");NewsDesc.Text=T("Встречай игроков и открывай новые визуалы.","Meet players and discover new visuals.");NewsLink.Content=T("Подробнее →","Learn more →");
        UpdateHead.Text=T("ОБНОВЛЕНИЯ","UPDATES");UpdateDesc.Text=T("Мод обновляется перед запуском.","The mod updates before launch.");ReleaseLink.Content=T("Все обновления →","All updates →");
        WinterHead.Text=T("ЗИМНИЙ СЕЗОН","WINTER SEASON");WinterTitle.Text=T("Снежная косметика","Winter cosmetics");WinterDesc.Text=T("Питомцы, шапки и ледяные эффекты.","Pets, hats and icy effects.");WinterLink.Content=T("Открыть Plus →","Explore Plus →");
        InstHeader.Text=T("Установки","Installations");InstDesc.Text=T("Управление отдельным игровым профилем.","Manage your isolated game profile.");Repair.Content=T("Установить / проверить","Install / repair");OpenFolder.Content=T("Папка игры","Game folder");Official.Content=T("Официальный лаунчер","Official launcher");InstInfo.Text=T("Minecraft и Java загружаются с официальных источников. Мод и Fabric API проверяются перед установкой.","Minecraft and Java use official downloads. The mod and Fabric API are verified before installation.");
        SkinHeader.Text=T("Скины","Skins");SkinInfo.Text=T("Загрузите PNG 64×64. Скин будет виден пользователям IceVisuals Community с обновлённым модом.","Upload a 64×64 PNG. The skin is visible to updated IceVisuals Community clients.");SkinPlayer.Text=iceProfile?.Nick??T("Профиль не подключён","Profile not connected");SkinLogin.Content=T("Войти в IceVisuals","Sign in to IceVisuals");ChangeSkin.Content=T("Загрузить PNG","Upload PNG");ResetSkin.Content=T("Сбросить скин","Reset skin");IceSignOut.Content=T("Выйти из IceVisuals","Sign out of IceVisuals");
        SettingsHeader.Text=T("Настройки","Settings");SettingsDesc.Text=T("Настройте запуск и авторизацию.","Configure launch and authentication.");RamLabel.Text=T("Оперативная память","Memory");AuthHeader.Text=T("Прямой запуск Microsoft","Microsoft direct launch");AuthInfo.Text=T("Для независимого запуска требуется одобренный Microsoft/Minecraft Application Client ID проекта. Если его нет, можно использовать официальный Minecraft Launcher.","Independent launch needs this project's approved Microsoft/Minecraft Application Client ID. Otherwise, use the official Minecraft Launcher.");Save.Content=T("Сохранить","Save");SignOut.Content=T("Выйти из Microsoft","Sign out of Microsoft");SettingsNote.Text=T("Пароли не сохраняются. Сессия IceVisuals хранится в конфигурации игрового профиля.","Passwords are not saved. The IceVisuals session is stored in the game profile.");Footer.Text=T("Minecraft Java Edition • Неофициальный лаунчер","Minecraft Java Edition • Unofficial launcher");
        GamesHeader.Text=T("ИГРОВОЙ ПРОФИЛЬ","GAME PROFILE");DashboardRepair.Content=T("Проверить","Verify");DashboardFolder.Content=T("Папка игры","Game folder");UpdateChrome();UpdateOnline();
        VersionText();
    }
    void VersionText()
    {
        LatestTitle.Text=latest==""?T("Последняя версия","Latest version"):"IceVisuals "+latest;
        SidebarStatus.Text=latest==""?T("Версия недоступна","Version unavailable"):"v"+latest+" • Fabric";
        InstalledVersion.Text=installed==""?T("Не установлен","Not installed"):T("Установлен IceVisuals ","Installed IceVisuals ")+installed;
        DashboardInstall.Text=InstalledVersion.Text;
        InstallHint.Text=latest==""?T("Проверка обновлений при запуске","Updates checked on launch"):installed==latest?T("Актуальная версия: ","Up to date: ")+latest:T("Доступен IceVisuals ","Available: IceVisuals ")+latest;
    }
    async Task RefreshOnline(){if(onlinePending)return;onlinePending=true;try{onlineCount=await IceAccount.Online();UpdateOnline();}finally{onlinePending=false;}}
    void UpdateOnline()=>OnlineStatus.Text=T("Онлайн: ","Online: ")+(onlineCount?.ToString()??"—");
    async Task Refresh()
    {
        try{using var cts=new CancellationTokenSource(TimeSpan.FromSeconds(22));latest=(await Installer.Latest(cts.Token)).Version;}catch{}VersionText();
    }
    internal void PreviewSettings()=>Page(SettingsPage);
    void Page(FrameworkElement selected)
    {
        foreach(var view in new FrameworkElement[]{HomePage,InstallPage,SkinPage,SettingsPage})view.Visibility=view==selected?Visibility.Visible:Visibility.Collapsed;
        var active=new SolidColorBrush(Color.FromRgb(40,85,115));
        foreach(var b in new[]{HomeNav,InstallNav,SkinNav,SettingsNav})b.Background=Brushes.Transparent;
        (selected==HomePage?HomeNav:selected==InstallPage?InstallNav:selected==SkinPage?SkinNav:SettingsNav).Background=active;
    }
    void Busy(bool b)
    {
        Play.IsEnabled=DashboardRepair.IsEnabled=Repair.IsEnabled=Official.IsEnabled=ProfileButton.IsEnabled=SkinLogin.IsEnabled=Save.IsEnabled=SignOut.IsEnabled=Ram.IsEnabled=ClientId.IsEnabled=!b;
        HomeNav.IsEnabled=InstallNav.IsEnabled=SkinNav.IsEnabled=SettingsNav.IsEnabled=Gear.IsEnabled=LanguageButton.IsEnabled=!b;
        Cancel.Visibility=b?Visibility.Visible:Visibility.Collapsed;
        Progress.IsIndeterminate=b;
    }
    void Report(string message,double percentage){ProgressText.Text=message;Progress.IsIndeterminate=false;Progress.Value=Math.Clamp(percentage,0,100);}
    async Task Run(Func<CancellationToken,Task> action)
    {
        if(operation!=null)return;var cts=new CancellationTokenSource();operation=cts;Page(HomePage);Busy(true);
        try{await action(cts.Token);}
        catch(OperationCanceledException){ProgressText.Text=T("Отменено","Cancelled");}
        catch(Exception e){
            string message=e.Message;
            if(player?.Session.AccessToken is string token&&!string.IsNullOrEmpty(token))message=message.Replace(token,"[redacted]");
            if(message.Length>500)message=message[..500];ProgressText.Text=T("Ошибка: ","Error: ")+message;
            MessageBox.Show(message,"IceVisuals Launcher",MessageBoxButton.OK,MessageBoxImage.Warning);
        }
        finally{operation=null;cts.Dispose();Busy(false);installed=Installer.Installed();VersionText();}
    }
    IProgress<(string,double)> Reporter()=>new System.Progress<(string,double)>(p=>Report(p.Item1,p.Item2));
    async Task Authenticate(CancellationToken ct)
    {
        string id=ClientId.Text.Trim();if(!Guid.TryParse(id,out _))throw new InvalidOperationException(T("Сначала укажите одобренный Application Client ID проекта в настройках.","First configure the approved application Client ID in Settings."));
        SavePrefs();
        ProgressText.Text=T("Запрашиваем код Microsoft…","Requesting Microsoft code…");
        player=await MicrosoftLogin.Login(id,(code,url)=>{
            ProgressText.Text=T("Введите код в браузере: ","Enter code in your browser: ")+code;
            Open(url);
            MessageBox.Show(T("В браузере Microsoft введите код: ","Enter this code in Microsoft: ")+code+T("\nПодтвердите только собственный запрос. Затем вернитесь в лаунчер.","\nConfirm only your own request, then return to the launcher."),"IceVisuals • Microsoft",MessageBoxButton.OK,MessageBoxImage.Information);
        },ct);
        UpdateText();
        LoadSkin();
        ProgressText.Text=T("Вход выполнен: ","Signed in: ")+player.Session.Username;
    }
    async Task InstallOfficial(CancellationToken ct)
    {
        SavePrefs();var p=await Installer.Prepare(Reporter(),ct);latest=p.Version;
        Installer.RegisterOfficial(p,Memory);
        Report(T("Выберите IceVisuals в официальном Minecraft Launcher.","Select IceVisuals in the official Minecraft Launcher."),100);Installer.OpenOfficial();
    }
    async void PlayClick(object sender,RoutedEventArgs e)
    {
        if(gameProcess!=null&&!gameProcess.HasExited){MessageBox.Show(T("Minecraft уже запущен.","Minecraft is already running."),"IceVisuals");return;}
        if(!Guid.TryParse(ClientId.Text.Trim(),out _)){
            if(MessageBox.Show(T("Для прямого запуска нужен одобренный Client ID IceVisuals. Запустить через официальный Minecraft Launcher?","Direct launch needs an approved IceVisuals Client ID. Use the official Minecraft Launcher?"),"IceVisuals",MessageBoxButton.YesNo)==MessageBoxResult.Yes)await Run(InstallOfficial);else Page(SettingsPage);return;
        }
        await Run(async ct=>{
            if(player==null||player.Expires<=DateTimeOffset.UtcNow)await Authenticate(ct);
            var p=await Installer.Prepare(Reporter(),ct);latest=p.Version;
            if(player==null||player.Expires<=DateTimeOffset.UtcNow)await Authenticate(ct);
            gameProcess=await Installer.Launch(p,player!.Session,Memory,Reporter(),ct);Report(T("Minecraft запущен!","Minecraft is running!"),100);
        });
    }
    async void RepairClick(object sender,RoutedEventArgs e)=>await Run(async ct=>{SavePrefs();var p=await Installer.Prepare(Reporter(),ct);latest=p.Version;Report(T("IceVisuals и Fabric готовы. Minecraft скачивается при первом запуске.","IceVisuals and Fabric ready. Minecraft downloads on first launch."),100);});
    async void OfficialClick(object sender,RoutedEventArgs e)=>await Run(InstallOfficial);
    async Task RestoreIce(){
        try{iceProfile=await IceAccount.Restore();}catch{}UpdateText();
    }
    async void ProfileClick(object sender,RoutedEventArgs e)
    {
        if(accountBusy)return;
        if(iceProfile!=null){Page(SkinPage);return;}
        var dialog=new Window{Owner=this,Title="IceVisuals • Account",Width=410,SizeToContent=SizeToContent.Height,ResizeMode=ResizeMode.NoResize,WindowStartupLocation=WindowStartupLocation.CenterOwner,Background=new SolidColorBrush(Color.FromRgb(15,32,52)),FontFamily=FontFamily};
        var panel=new StackPanel{Margin=new Thickness(24)};
        panel.Children.Add(new TextBlock{Text=T("Войти в IceVisuals","Sign in to IceVisuals"),FontSize=23,FontWeight=FontWeights.Bold});
        panel.Children.Add(new TextBlock{Text=T("Используйте ник и пароль от сайта IceVisuals.","Use your IceVisuals website username and password."),Margin=new Thickness(0,8,0,16)});
        panel.Children.Add(new TextBlock{Text=T("Ник","Username")});var nick=new TextBox{Margin=new Thickness(0,5,0,12)};panel.Children.Add(nick);
        panel.Children.Add(new TextBlock{Text=T("Пароль","Password")});var pass=new PasswordBox{Margin=new Thickness(0,5,0,16),MinHeight=44,Padding=new Thickness(12),Background=new SolidColorBrush(Color.FromRgb(23,44,66)),Foreground=Brushes.White,BorderBrush=new SolidColorBrush(Color.FromRgb(69,101,128))};panel.Children.Add(pass);
        var enter=new Button{Content=T("Войти","Sign in"),IsDefault=true,Background=new SolidColorBrush(Color.FromRgb(40,85,115))};panel.Children.Add(enter);
        bool browser=false;var browserButton=new Button{Content=T("Войти через сайт (резервный способ)","Sign in through website (fallback)"),Margin=new Thickness(0,9,0,0)};panel.Children.Add(browserButton);browserButton.Click+=(_,_)=>{browser=true;dialog.DialogResult=true;};
        enter.Click+=(_,_)=>{if(nick.Text.Trim().Length>0&&pass.Password.Length>0)dialog.DialogResult=true;};
        dialog.Content=panel;
        if(dialog.ShowDialog()!=true){pass.Clear();return;}
        accountBusy=true;ProfileButton.IsEnabled=SkinLogin.IsEnabled=false;
        try{
            if(browser){pass.Clear();BrowserLogin();}
            else{iceProfile=await IceAccount.Login(nick.Text.Trim(),pass.Password);UpdateText();}
        }
        catch(System.Net.Http.HttpRequestException ex)when(ex.StatusCode==null){
            pass.Clear();
            string message=T("Не удалось установить защищённое соединение с icevisualss.pages.dev. Проверка сертификатов не отключена. Открыть безопасный вход через сайт?\n\n","Could not establish a secure connection to icevisualss.pages.dev. Certificate validation is enabled. Open secure website sign-in?\n\n")+IceAccount.NetworkDetails(ex);
            if(MessageBox.Show(message,"IceVisuals",MessageBoxButton.YesNo,MessageBoxImage.Warning)==MessageBoxResult.Yes)BrowserLogin();
        }
        catch(TaskCanceledException){pass.Clear();if(MessageBox.Show(T("Сайт не ответил. Открыть вход через сайт?","The site timed out. Open website sign-in?"),"IceVisuals",MessageBoxButton.YesNo)==MessageBoxResult.Yes)BrowserLogin();}
        catch(Exception ex){MessageBox.Show(ex.Message,"IceVisuals");}
        finally{pass.Clear();accountBusy=false;ProfileButton.IsEnabled=SkinLogin.IsEnabled=true;}
    }
    void BrowserLogin(){
        try{
            var request=IceAccount.NewBrowserRequest();
            var dlg=new Window{Owner=this,Title="IceVisuals • HTTPS",Width=500,SizeToContent=SizeToContent.Height,ResizeMode=ResizeMode.NoResize,WindowStartupLocation=WindowStartupLocation.CenterOwner,Background=new SolidColorBrush(Color.FromRgb(15,32,52)),FontFamily=FontFamily};
            var panel=new StackPanel{Margin=new Thickness(24)};
            panel.Children.Add(new TextBlock{Text=T("Вход через сайт","Website sign-in"),FontSize=23,FontWeight=FontWeights.Bold});
            panel.Children.Add(new TextBlock{Text=T("Открой сайт, подтверди свой запрос и скопируй код. Вставь его сюда — в Minecraft повторять вход не нужно.","Open the site, approve your request and copy the code. Paste it here; no repeat sign-in inside Minecraft."),Margin=new Thickness(0,8,0,12)});
            panel.Children.Add(new TextBlock{Text=T("Запрос: ","Request: ")+request.Challenge[..12]+" • "+T("Устройство: ","Device: ")+request.Hwid[..12],Margin=new Thickness(0,0,0,12)});
            var open=new Button{Content=T("Открыть официальный сайт","Open official website"),Margin=new Thickness(0,0,0,12)};panel.Children.Add(open);open.Click+=(_,_)=>Open(request.Url);
            var code=new TextBox{MaxLength=2048,Margin=new Thickness(0,0,0,12)};panel.Children.Add(code);
            var submit=new Button{Content=T("Подтвердить код","Confirm code"),IsDefault=true};panel.Children.Add(submit);
            submit.Click+=(_,_)=>{try{iceProfile=IceAccount.AcceptBrowser(code.Text,request);code.Clear();dlg.DialogResult=true;}catch(Exception ex){MessageBox.Show(ex.Message,"IceVisuals");}};
            dlg.Content=panel;dlg.ShowDialog();code.Clear();UpdateText();
        }catch(Exception ex){MessageBox.Show(ex.Message,"IceVisuals");}
    }
    void IceSignOutClick(object sender,RoutedEventArgs e){if(accountBusy)return;IceAccount.Clear();iceProfile=null;UpdateText();}
    void SignOutClick(object sender,RoutedEventArgs e){player=null;LoadSkin();UpdateText();}
    void SaveClick(object sender,RoutedEventArgs e)
    {
        if(ClientId.Text.Trim()!=""&&!Guid.TryParse(ClientId.Text.Trim(),out _)){MessageBox.Show(T("Некорректный Client ID.","Invalid Client ID."),"IceVisuals");return;}
        try {if(prefs.ClientId!=ClientId.Text.Trim())player=null;SavePrefs();UpdateText();MessageBox.Show(T("Настройки сохранены.","Settings saved."),"IceVisuals");}catch(Exception x){MessageBox.Show(x.Message,"IceVisuals");}
    }
    void ToggleLanguage(object sender,RoutedEventArgs e){eng=!eng;try{SavePrefs();}catch{}UpdateText();}
    void CancelClick(object sender,RoutedEventArgs e){operation?.Cancel();ProgressText.Text=T("Отмена…","Cancelling…");}
    void HomeClick(object sender,RoutedEventArgs e)=>Page(HomePage);
    void InstallClick(object sender,RoutedEventArgs e)=>Page(InstallPage);
    void SkinClick(object sender,RoutedEventArgs e)=>Page(SkinPage);
    void SettingsClick(object sender,RoutedEventArgs e)=>Page(SettingsPage);
    void WebsiteClick(object sender,RoutedEventArgs e)=>Open("https://icevisualss.pages.dev/");
    void AccountClick(object sender,RoutedEventArgs e)=>Open("https://icevisualss.pages.dev/account");
    void ReleasesClick(object sender,RoutedEventArgs e)=>Open("https://github.com/anistatana112-svg/IceVisuals/releases");
    void LoadSkin(){
        try{var bytes=File.ReadAllBytes(IceAccount.SkinFile);if(bytes.Length==16384){var bitmap=BitmapSource.Create(64,64,96,96,PixelFormats.Bgra32,null,bytes,256);SkinImage.Source=bitmap;return;}}catch{}
        SkinImage.Source=new BitmapImage(new Uri("pack://application:,,,/Assets/logo.png"));
    }
    void ChangeSkinClick(object sender,RoutedEventArgs e){
        var dlg=new Microsoft.Win32.OpenFileDialog{Filter="Minecraft PNG (*.png)|*.png",CheckFileExists=true};
        if(dlg.ShowDialog(this)!=true)return;
        try{
            if(new FileInfo(dlg.FileName).Length>1024*1024)throw new InvalidDataException("PNG > 1 MB");
            using var input=File.OpenRead(dlg.FileName);
            var decoder=new PngBitmapDecoder(input,BitmapCreateOptions.PreservePixelFormat,BitmapCacheOption.OnLoad);
            var frame=decoder.Frames[0];if(frame.PixelWidth!=64||frame.PixelHeight!=64)throw new InvalidDataException(T("Нужен PNG 64×64.","A 64×64 PNG is required."));
            var image=new FormatConvertedBitmap(frame,PixelFormats.Bgra32,null,0);var bytes=new byte[16384];image.CopyPixels(bytes,256,0);
            Installer.Atomic(IceAccount.SkinFile,bytes);LoadSkin();
        }catch(Exception ex){MessageBox.Show(ex.Message,"IceVisuals");}
    }
    void ResetSkinClick(object sender,RoutedEventArgs e){try{Installer.Atomic(IceAccount.SkinFile,Array.Empty<byte>());LoadSkin();}catch(Exception ex){MessageBox.Show(ex.Message,"IceVisuals");}}
    void FolderClick(object sender,RoutedEventArgs e){Directory.CreateDirectory(Installer.Game);Open(Installer.Game);}
}
