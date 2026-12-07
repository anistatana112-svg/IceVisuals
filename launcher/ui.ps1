$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName PresentationFramework,PresentationCore,WindowsBase
[Console]::OutputEncoding=[Text.UTF8Encoding]::new($false)
[xml]$xaml=@'
<Window xmlns="http://schemas.microsoft.com/winfx/2006/xaml/presentation"
 xmlns:x="http://schemas.microsoft.com/winfx/2006/xaml" Title="IceVisuals Launcher"
 Width="940" Height="620" MinWidth="800" MinHeight="560" WindowStartupLocation="CenterScreen"
 Background="#07101D" Foreground="#EEF7FF" FontFamily="Segoe UI" UseLayoutRounding="True">
 <Window.Resources>
  <Style TargetType="Button">
   <Setter Property="Foreground" Value="#DDEAF6"/><Setter Property="Background" Value="#17283B"/>
   <Setter Property="BorderThickness" Value="0"/><Setter Property="Padding" Value="16,11"/>
   <Setter Property="FontSize" Value="14"/><Setter Property="Cursor" Value="Hand"/>
   <Setter Property="Template"><Setter.Value><ControlTemplate TargetType="Button">
    <Border x:Name="B" Background="{TemplateBinding Background}" CornerRadius="9" Padding="{TemplateBinding Padding}">
     <ContentPresenter HorizontalAlignment="Center" VerticalAlignment="Center"/>
    </Border><ControlTemplate.Triggers><Trigger Property="IsMouseOver" Value="True"><Setter TargetName="B" Property="Opacity" Value=".83"/></Trigger><Trigger Property="IsEnabled" Value="False"><Setter TargetName="B" Property="Opacity" Value=".42"/></Trigger></ControlTemplate.Triggers>
   </ControlTemplate></Setter.Value></Setter>
  </Style>
  <Style TargetType="TextBlock"><Setter Property="TextWrapping" Value="Wrap"/></Style>
 </Window.Resources>
 <Grid Margin="16">
  <Grid.ColumnDefinitions><ColumnDefinition Width="190"/><ColumnDefinition Width="16"/><ColumnDefinition Width="*"/></Grid.ColumnDefinitions>
  <Border CornerRadius="14" Background="#101E30" Padding="16">
   <DockPanel LastChildFill="True">
    <StackPanel DockPanel.Dock="Bottom">
     <Border Background="#20384B" CornerRadius="8" Padding="12" Margin="0,8,0,0"><StackPanel>
      <TextBlock Text="❄  ICEVISUALS" Foreground="#8AE6FF" FontSize="13" FontWeight="SemiBold"/>
      <TextBlock Text="Launcher 1.0.0" Foreground="#9BB3C9" FontSize="11" Margin="0,4,0,0"/>
     </StackPanel></Border>
    </StackPanel>
    <StackPanel>
     <TextBlock Text="ICEVISUALS" FontWeight="Bold" FontSize="23" Foreground="#D8F9FF"/>
     <TextBlock Text="L A U N C H E R" Foreground="#82C5E5" FontSize="10" Margin="0,4,0,26"/>
     <Button Name="Home" Content="⌂   Главная" Background="#24546B" Margin="0,0,0,8"/>
     <Button Name="Account" Content="◉   Аккаунт" Margin="0,0,0,8"/>
     <Button Name="News" Content="▤   Обновления" Margin="0,0,0,8"/>
     <Button Name="Folder" Content="▣   Папка игры" Margin="0,0,0,8"/>
     <Button Name="Site" Content="↗   Сайт" Margin="0,0,0,8"/>
     <TextBlock Text="Официальный вход Microsoft — в Minecraft Launcher." FontSize="11" Foreground="#93A9BD" Margin="0,20,0,0"/>
    </StackPanel>
   </DockPanel>
  </Border>
  <Grid Grid.Column="2">
   <Grid.RowDefinitions><RowDefinition Height="220"/><RowDefinition Height="12"/><RowDefinition Height="Auto"/><RowDefinition Height="12"/><RowDefinition Height="*"/></Grid.RowDefinitions>
   <Border CornerRadius="15" ClipToBounds="True">
    <Border.Background><LinearGradientBrush StartPoint="0,0" EndPoint="1,1"><GradientStop Color="#122A42" Offset="0"/><GradientStop Color="#0B1B2E" Offset=".6"/><GradientStop Color="#173C53" Offset="1"/></LinearGradientBrush></Border.Background>
    <Grid>
     <Viewbox HorizontalAlignment="Right" VerticalAlignment="Center" Width="270" Opacity=".75" Margin="0,0,-20,0">
      <Canvas Width="280" Height="220">
       <Polygon Points="20,210 108,18 174,210" Fill="#1C5374"/><Polygon Points="108,18 136,99 174,210 108,150" Fill="#3698B5"/>
       <Polygon Points="108,18 136,99 112,83 83,94" Fill="#D0FAFF"/>
       <Polygon Points="137,220 214,62 285,220" Fill="#286986"/><Polygon Points="214,62 242,124 285,220 214,170" Fill="#53B6CD"/>
       <Polygon Points="214,62 242,124 215,114 190,129" Fill="#C2F4FF"/>
       <Polygon Points="0,220 56,108 111,220" Fill="#3E84A0"/><Polygon Points="56,108 81,160 56,149 36,159" Fill="#B2E8F5"/>
       <Path Stroke="#85CFE8" StrokeThickness="1.4" Data="M0,40 L260,190 M70,0 L270,112 M0,140 L220,10" Opacity=".25"/>
       <Ellipse Fill="#E8FDFF" Width="5" Height="5" Canvas.Left="39" Canvas.Top="43"/><Ellipse Fill="#E8FDFF" Width="4" Height="4" Canvas.Left="243" Canvas.Top="24"/><Ellipse Fill="#E8FDFF" Width="3" Height="3" Canvas.Left="178" Canvas.Top="53"/>
      </Canvas>
     </Viewbox>
     <StackPanel Margin="24,20" HorizontalAlignment="Left" MaxWidth="390">
      <TextBlock Text="❄  NEON ICE / FABRIC" Foreground="#8CE4FC" FontSize="12" FontWeight="SemiBold"/>
      <TextBlock Text="Твой Minecraft.&#10;Твои визуалы." FontSize="31" FontWeight="Bold" Margin="0,12,0,8"/>
      <TextBlock Text="Все визуальные модули IceVisuals в одном игровом профиле." Foreground="#BCD1E5" FontSize="14" MaxWidth="290" HorizontalAlignment="Left"/>
     </StackPanel>
    </Grid>
   </Border>
   <Grid Grid.Row="2">
    <Grid.ColumnDefinitions><ColumnDefinition/><ColumnDefinition Width="12"/><ColumnDefinition/><ColumnDefinition Width="12"/><ColumnDefinition/></Grid.ColumnDefinitions>
    <Border Background="#101E30" CornerRadius="11" Padding="15"><StackPanel><TextBlock Text="MINECRAFT" Foreground="#8EA9C2" FontSize="11"/><TextBlock Text="1.21.11" FontSize="20" FontWeight="SemiBold" Margin="0,5,0,3"/><TextBlock Text="Fabric / Java 21" Foreground="#8AE6FF" FontSize="11"/></StackPanel></Border>
    <Border Grid.Column="2" Background="#101E30" CornerRadius="11" Padding="15"><StackPanel><TextBlock Text="ICEVISUALS" Foreground="#8EA9C2" FontSize="11"/><TextBlock Name="Installed" Text="Не установлен" FontSize="17" FontWeight="SemiBold" Margin="0,5,0,3"/><TextBlock Name="Latest" Text="Проверяем релиз…" Foreground="#8AE6FF" FontSize="11"/></StackPanel></Border>
    <Border Grid.Column="4" Background="#101E30" CornerRadius="11" Padding="15"><StackPanel><TextBlock Text="ПАМЯТЬ" Foreground="#8EA9C2" FontSize="11"/><ComboBox Name="RAM" Margin="0,7,0,4" FontSize="15"><ComboBoxItem Content="2 ГБ" Tag="2048"/><ComboBoxItem Content="3 ГБ" Tag="3072"/><ComboBoxItem Content="4 ГБ" Tag="4096" IsSelected="True"/><ComboBoxItem Content="6 ГБ" Tag="6144"/><ComboBoxItem Content="8 ГБ" Tag="8192"/><ComboBoxItem Content="12 ГБ" Tag="12288"/><ComboBoxItem Content="16 ГБ" Tag="16384"/></ComboBox><TextBlock Text="Для Minecraft" Foreground="#8FA8BE" FontSize="11"/></StackPanel></Border>
   </Grid>
   <Border Grid.Row="4" CornerRadius="12" Background="#101E30" Padding="18">
    <Grid><Grid.RowDefinitions><RowDefinition Height="Auto"/><RowDefinition Height="Auto"/><RowDefinition Height="*"/><RowDefinition Height="Auto"/></Grid.RowDefinitions>
     <TextBlock Name="Status" Text="Проверка установки…" FontSize="15" FontWeight="SemiBold"/>
     <TextBlock Name="Detail" Grid.Row="1" Text="Отдельная папка игры, автоматическое обновление мода." Foreground="#9CB4CB" FontSize="12" Margin="0,6,0,8"/>
     <StackPanel Grid.Row="2" VerticalAlignment="Center"><ProgressBar Name="Progress" Height="5" Foreground="#80E7FF" Background="#203347" Visibility="Collapsed" IsIndeterminate="True"/></StackPanel>
     <Grid Grid.Row="3"><Grid.ColumnDefinitions><ColumnDefinition Width="2*"/><ColumnDefinition Width="10"/><ColumnDefinition Width="*"/></Grid.ColumnDefinitions>
      <Button Name="Install" Content="Установить и играть" Background="#98E5F8" Foreground="#08273A" FontWeight="Bold" FontSize="16" Padding="16,14"/>
      <Button Name="Play" Grid.Column="2" Content="Открыть Minecraft" Padding="12,14"/>
     </Grid>
    </Grid>
   </Border>
  </Grid>
 </Grid>
</Window>
'@
$reader=[System.Xml.XmlNodeReader]::new($xaml)
$w=[Windows.Markup.XamlReader]::Load($reader)
$ui=@{}
foreach($n in @('Home','Account','News','Folder','Site','Installed','Latest','RAM','Status','Detail','Progress','Install','Play')){$ui[$n]=$w.FindName($n)}
function Open-Link($url){Start-Process $url}
function Open-Minecraft {
 try {
  $app=Get-StartApps -ErrorAction SilentlyContinue | Where-Object {$_.Name -match '^Minecraft Launcher$|^Лаунчер Minecraft$'} | Select-Object -First 1
  if($app){Start-Process explorer.exe ('shell:AppsFolder\'+$app.AppID);return}
  foreach($p in @("$env:ProgramFiles\Minecraft Launcher\MinecraftLauncher.exe", "${env:ProgramFiles(x86)}\Minecraft Launcher\MinecraftLauncher.exe","$env:LOCALAPPDATA\Programs\Minecraft Launcher\MinecraftLauncher.exe")){
   if(Test-Path -LiteralPath $p){Start-Process -FilePath $p;return}
  }
  $ui.Status.Text='Установите официальный Minecraft Launcher'
  Open-Link 'https://www.minecraft.net/download'
 }catch{$ui.Detail.Text='Не удалось открыть Minecraft Launcher: '+$_.Exception.Message}
}
$ui.Account.Add_Click({Open-Link 'https://icevisualss.pages.dev/account'})
$ui.News.Add_Click({Open-Link 'https://github.com/anistatana112-svg/IceVisuals/releases'})
$ui.Site.Add_Click({Open-Link 'https://icevisualss.pages.dev/'})
$ui.Folder.Add_Click({$p=Join-Path $env:APPDATA 'IceVisualsLauncher\game';[void][IO.Directory]::CreateDirectory($p);Start-Process explorer.exe ('"'+$p+'"')})
$ui.Home.Add_Click({$ui.Status.Text='IceVisuals Launcher';$ui.Detail.Text='Выберите объём памяти и установите актуальную версию.'})
$ui.Play.Add_Click({Open-Minecraft})
$script:proc=$null
$script:mode=''
$script:state=$null
$script:ramInit=$false
$timer=[Windows.Threading.DispatcherTimer]::new()
$timer.Interval=[TimeSpan]::FromMilliseconds(250)
function Apply-State($s){
 $script:state=$s
 $ui.Installed.Text=if($s.installed){'v'+$s.installed}else{'Не установлен'}
 $ui.Latest.Text=if($s.latest){'Последняя: v'+$s.latest}else{'Версия недоступна'}
 if(-not $script:ramInit){foreach($i in $ui.RAM.Items){if([int]$i.Tag -eq $s.ram){$ui.RAM.SelectedItem=$i;break}};$script:ramInit=$true}
 $ui.Install.Content=if($s.ready -and $s.installed -eq $s.latest){'Проверить и играть'}elseif($s.installed){'Обновить и играть'}else{'Установить и играть'}
}
function Begin-Job($argsLine,$mode){
 if($script:proc){return}
 try{
  $psi=[Diagnostics.ProcessStartInfo]::new()
  $psi.FileName=$env:ICE_LAUNCHER_EXE;$psi.Arguments=$argsLine;$psi.UseShellExecute=$false;$psi.CreateNoWindow=$true
  $psi.RedirectStandardOutput=$true;$psi.RedirectStandardError=$true
  $psi.StandardOutputEncoding=[Text.UTF8Encoding]::new($false);$psi.StandardErrorEncoding=[Text.UTF8Encoding]::new($false)
  $script:proc=[Diagnostics.Process]::Start($psi);$script:mode=$mode
  $script:outTask=$script:proc.StandardOutput.ReadToEndAsync()
  $script:errTask=$script:proc.StandardError.ReadToEndAsync()
  $ui.Install.IsEnabled=$false;$ui.Play.IsEnabled=$false;$ui.RAM.IsEnabled=$false
  $ui.Progress.Visibility='Visible';$timer.Start()
 }catch{$ui.Status.Text='Ошибка запуска';$ui.Detail.Text=$_.Exception.Message;$script:proc=$null}
}
$timer.Add_Tick({
 if(-not $script:proc -or -not $script:proc.HasExited -or -not $script:outTask.IsCompleted -or -not $script:errTask.IsCompleted){return}
 $timer.Stop();$p=$script:proc;$script:proc=$null;$ui.Install.IsEnabled=$true;$ui.Play.IsEnabled=$true;$ui.RAM.IsEnabled=$true;$ui.Progress.Visibility='Collapsed'
 try{
  $s=$script:outTask.Result | ConvertFrom-Json
  Apply-State $s
  if($s.error){$ui.Status.Text='Не удалось завершить проверку';$ui.Detail.Text=$s.error}
  elseif($script:mode -eq 'install' -and $p.ExitCode -eq 0){$ui.Status.Text='IceVisuals готов к игре';$ui.Detail.Text='В Minecraft Launcher выберите профиль IceVisuals • 1.21.11 и нажмите «Играть».';Open-Minecraft}
  elseif($s.ready){$ui.Status.Text=if($s.latest -and $s.installed -ne $s.latest){'Доступно обновление'}else{'Игровой профиль готов'};$ui.Detail.Text='Миры и моды хранятся в отдельной папке.'}
  else{$ui.Status.Text='Готов к установке';$ui.Detail.Text='Для первого запуска потребуется официальный Minecraft Launcher.'}
 }catch{$ui.Status.Text='Ошибка подготовки';$ui.Detail.Text=$_.Exception.Message}
 finally{$p.Dispose()}
})
$ui.Install.Add_Click({
 if(Get-Process -Name MinecraftLauncher,Minecraft -ErrorAction SilentlyContinue){$ui.Status.Text='Закройте Minecraft Launcher';$ui.Detail.Text='Закройте его перед установкой, чтобы изменения профиля сохранились.';return}
 $ram=[int]$ui.RAM.SelectedItem.Tag
 $ui.Status.Text='Устанавливаю IceVisuals…';$ui.Detail.Text='Загрузка Fabric Loader, Fabric API и последнего JAR. Не закрывайте окно.'
 Begin-Job ('--install '+$ram) 'install'
})
$w.Add_Closing({param($sender,$e) if($script:proc -and -not $script:proc.HasExited -and $script:mode -eq 'install'){$e.Cancel=$true;$ui.Detail.Text='Дождитесь завершения установки, чтобы не прерывать запись файлов.'}})
$w.Add_ContentRendered({if(-not $script:proc -and -not $script:state){Begin-Job '--status' 'status'}})
[void]$w.ShowDialog()
