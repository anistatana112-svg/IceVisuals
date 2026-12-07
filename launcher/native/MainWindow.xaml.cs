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
    CancellationTokenSource? operation;
    Process? gameProcess;
    string latest="",installed="";
    bool eng;
    readonly string settingsFile=Path.Combine(Installer.Root,"launcher-settings.json");
    public MainWindow(bool preview=false)
    {
        InitializeComponent();
        try{if(!preview&&File.Exists(settingsFile))prefs=JsonSerializer.Deserialize<Preferences>(File.ReadAllBytes(settingsFile))??new();}catch{}
        eng=prefs.English;ClientId.Text=prefs.ClientId;LocalPath.Text=Installer.Game;
        foreach(ComboBoxItem i in Ram.Items)if(i.Tag?.ToString()==prefs.Ram.ToString())Ram.SelectedItem=i;
        installed=preview?"":Installer.Installed();if(preview)latest="1.2.9";UpdateText();
        if(!preview)Loaded+=async(_,_)=>await Refresh();
        Closing+=(_,e)=>{if(operation!=null){if(MessageBox.Show(T("Отменить текущую операцию и закрыть лаунчер?","Cancel the current operation and close?"),"IceVisuals",MessageBoxButton.YesNo)!=MessageBoxResult.Yes){e.Cancel=true;return;}operation.Cancel();}};
    }
    string T(string ru,string en)=>eng?en:ru;
    static void Open(string target){Process.Start(new ProcessStartInfo(target){UseShellExecute=true});}
    int Memory=>int.TryParse((Ram.SelectedItem as ComboBoxItem)?.Tag?.ToString(),out int r)?Math.Clamp(r,2048,16384):4096;
    void SavePrefs(){prefs=new(Memory,ClientId.Text.Trim(),eng);Installer.Atomic(settingsFile,JsonSerializer.SerializeToUtf8Bytes(prefs));}
    void UpdateText()
    {
        LanguageButton.Content=eng?"EN":"RU";MenuLabel.Text=T("МЕНЮ","MENU");HomeNav.Content=T("⌂   Главная","⌂   Home");InstallNav.Content=T("▣   Установки","▣   Installations");SkinNav.Content=T("◉   Скины","◉   Skins");SettingsNav.Content=T("⚙   Настройки","⚙   Settings");Website.Content=T("↗   Сайт IceVisuals","↗   IceVisuals website");
        ProfileName.Text=player?.Session.Username??T("Войти в Microsoft","Sign in to Microsoft");ProfileHint.Text=T("Профиль игрока","Player profile");
        Season.Text=T("  /  ЗИМНИЙ СЕЗОН","  /  WINTER SEASON");Hero.Text=T("Зимний мир ждёт","Winter awaits");Subtitle.Text=T("Твои визуалы. Твоя игра. Открой Minecraft по-новому.","Your visuals. Your game. Experience Minecraft anew.");
        Play.Content=T("▶   Играть","▶   Play");Cancel.Content=T("Отмена","Cancel");ProgressText.Text=T("Готов к запуску","Ready to launch");
        NewsHead.Text=T("НОВОСТИ","NEWS");NewsDesc.Text=T("Встречай игроков и открывай новые визуалы.","Meet players and discover new visuals.");NewsLink.Content=T("Подробнее →","Learn more →");
        UpdateHead.Text=T("ОБНОВЛЕНИЯ","UPDATES");UpdateDesc.Text=T("Мод обновляется перед запуском.","The mod updates before launch.");ReleaseLink.Content=T("Все обновления →","All updates →");
        WinterHead.Text=T("ЗИМНИЙ СЕЗОН","WINTER SEASON");WinterTitle.Text=T("Снежная косметика","Winter cosmetics");WinterDesc.Text=T("Питомцы, шапки и ледяные эффекты.","Pets, hats and icy effects.");WinterLink.Content=T("Открыть Plus →","Explore Plus →");
        InstHeader.Text=T("Установки","Installations");InstDesc.Text=T("Управление отдельным игровым профилем.","Manage your isolated game profile.");Repair.Content=T("Установить / проверить","Install / repair");OpenFolder.Content=T("Папка игры","Game folder");Official.Content=T("Официальный лаунчер","Official launcher");InstInfo.Text=T("Minecraft и Java загружаются с официальных источников. Мод и Fabric API проверяются перед установкой.","Minecraft and Java use official downloads. The mod and Fabric API are verified before installation.");
        SkinHeader.Text=T("Скины","Skins");SkinInfo.Text=T("Войдите в Microsoft для просмотра профиля Minecraft.","Sign in to Microsoft to view your Minecraft profile.");SkinPlayer.Text=player?.Session.Username??T("Профиль не подключён","Profile not connected");SkinLogin.Content=T("Войти в Microsoft","Sign in to Microsoft");ChangeSkin.Content=T("Изменить скин","Change skin");
        SettingsHeader.Text=T("Настройки","Settings");SettingsDesc.Text=T("Настройте запуск и авторизацию.","Configure launch and authentication.");RamLabel.Text=T("Оперативная память","Memory");AuthHeader.Text=T("Прямой запуск Microsoft","Microsoft direct launch");AuthInfo.Text=T("Для независимого запуска требуется одобренный Microsoft/Minecraft Application Client ID проекта. Если его нет, можно использовать официальный Minecraft Launcher.","Independent launch needs this project's approved Microsoft/Minecraft Application Client ID. Otherwise, use the official Minecraft Launcher.");Save.Content=T("Сохранить","Save");SignOut.Content=T("Выйти из Microsoft","Sign out of Microsoft");SettingsNote.Text=T("Пароли и игровые токены не сохраняются на диске.","Passwords and game tokens are not stored on disk.");Footer.Text=T("Minecraft Java Edition • Неофициальный лаунчер","Minecraft Java Edition • Unofficial launcher");
        VersionText();
    }
    void VersionText()
    {
        LatestTitle.Text=latest==""?T("Последняя версия","Latest version"):"IceVisuals "+latest;
        SidebarStatus.Text=latest==""?T("Версия недоступна","Version unavailable"):"v"+latest+" • Fabric";
        InstalledVersion.Text=installed==""?T("Не установлен","Not installed"):T("Установлен IceVisuals ","Installed IceVisuals ")+installed;
        InstallHint.Text=latest==""?T("Проверка обновлений при запуске","Updates checked on launch"):installed==latest?T("Актуальная версия: ","Up to date: ")+latest:T("Доступен IceVisuals ","Available: IceVisuals ")+latest;
    }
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
        Play.IsEnabled=Repair.IsEnabled=Official.IsEnabled=ProfileButton.IsEnabled=SkinLogin.IsEnabled=Save.IsEnabled=SignOut.IsEnabled=Ram.IsEnabled=ClientId.IsEnabled=!b;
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
        ProfileName.Text=player.Session.Username;SkinPlayer.Text=player.Session.Username;
        if(!string.IsNullOrWhiteSpace(player.Skin))try{
            var img=new BitmapImage();img.BeginInit();img.UriSource=new Uri(player.Skin);img.EndInit();SkinImage.Source=img;
        }catch{}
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
    async void ProfileClick(object sender,RoutedEventArgs e)
    {
        if(player!=null&&player.Expires>DateTimeOffset.UtcNow){Page(SkinPage);return;}
        if(!Guid.TryParse(ClientId.Text.Trim(),out _)){Page(SettingsPage);MessageBox.Show(T("Для прямого входа укажите одобренный Client ID проекта. Пока доступен официальный способ запуска.","Set the approved project Client ID for direct sign-in. Official launcher mode is available."),"IceVisuals");return;}
        await Run(Authenticate);
    }
    void SignOutClick(object sender,RoutedEventArgs e){player=null;SkinImage.Source=new BitmapImage(new Uri("pack://application:,,,/Assets/logo.png"));UpdateText();}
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
    void ChangeSkinClick(object sender,RoutedEventArgs e)=>Open("https://www.minecraft.net/msaprofile/mygames/editskin");
    void FolderClick(object sender,RoutedEventArgs e){Directory.CreateDirectory(Installer.Game);Open(Installer.Game);}
}
