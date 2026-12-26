// Deploy as a Google Apps Script web app. Configure MAIL_SECRET and APP_URL
// under Project Settings > Script properties. Never put secrets in this file.
function authorizeMail() {
  return MailApp.getRemainingDailyQuota()
}

function doPost(e) {
  const settings = PropertiesService.getScriptProperties()
  const secret = settings.getProperty('MAIL_SECRET')
  const base = settings.getProperty('APP_URL')
  const input = JSON.parse(e.postData.contents)
  const reply = text => ContentService.createTextOutput(text)
  if (!secret || secret.length < 32 || input.secret !== secret) return reply('denied')
  if (!/^https:\/\/[a-z0-9-]+\.onrender\.com$/.test(base)) return reply('invalid app')
  if (!/^[a-zA-Z0-9_-]{43}$/.test(input.token) ||
      !/^[^\s@,;<>]+@[^\s@,;<>]+\.[^\s@,;<>]+$/.test(input.email) ||
      !['VERIFY','RESET'].includes(input.purpose)) return reply('invalid request')
  if (!MailApp.getRemainingDailyQuota()) return reply('quota exceeded')
  const reset = input.purpose === 'RESET'
  const link = base + (reset ? '/reset-password#' : '/verify-email#') + input.token
  const title = reset ? 'Reset your SkillSwap password' : 'Verify your SkillSwap email'
  MailApp.sendEmail({
    to: input.email,
    name: 'SkillSwap',
    subject: title,
    body: title + '\n\n' + link + '\n\nThis single-use link expires in ' +
      (reset ? '30 minutes.' : '24 hours.') + '\nIf you did not request this, ignore this email.'
  })
  return reply('sent')
}
