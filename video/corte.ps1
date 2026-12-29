$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
  # Los puntos de corte son fotogramas del máster a 30 fps.
  $video = '[0:v]trim=end_frame=238,setpts=PTS-STARTPTS[v0];[0:v]trim=start_frame=596:end_frame=923,setpts=PTS-STARTPTS[v1];[0:v]trim=start_frame=1558:end_frame=1800,setpts=PTS-STARTPTS[v2];[v0][v1][v2]concat=n=3:v=1:a=0[v]'
  $audio = '[1:a]atrim=end_sample=380800,asetpts=PTS-STARTPTS,afade=t=out:st=7.86:d=0.073[a0];[1:a]atrim=start_sample=953600:end_sample=1476800,asetpts=PTS-STARTPTS,afade=t=in:d=0.06,afade=t=out:st=10.83:d=0.07[a1];[1:a]atrim=start_sample=2492800:end_sample=2880000,asetpts=PTS-STARTPTS,afade=t=in:d=0.06[a2];[a0][a1][a2]concat=n=3:v=0:a=1[a]'
  ffmpeg -v error -y -i Fabringo.mp4 -i composicion/assets/mezcla.wav -filter_complex "$video;$audio" -map '[v]' -map '[a]' -c:v libx264 -threads 5 -preset fast -crf 17 -pix_fmt yuv420p -c:a aac -b:a 192k -movflags +faststart Fabringo-TV.mp4
  if ($LASTEXITCODE) {throw 'Error al exportar el corte'}
} finally {Pop-Location}
