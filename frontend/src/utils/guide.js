/**
 * The site guide's "brain": a fixed list of things people want to do and
 * where to do them. No AI model or API key: we match the question's words
 * against each topic's keywords and reply with the best one.
 *
 * To teach the guide something new, add a topic here.
 */
export const TOPICS = [
  { id: 'food', keys: ['log food', 'add food', 'food', 'meal', 'eat', 'ate', 'calorie', 'kcal', 'breakfast', 'lunch', 'dinner', 'snack', 'nutrition', 'diet log'],
    answer: 'Open Nutrition and press Add food. Search for the food, choose the meal and servings, then press Add to log.', to: '/nutrition', label: 'Open Nutrition' },
  { id: 'custom-food', keys: ['custom food', 'not in list', 'not in the list', 'not found', 'can t find', 'cant find', 'own food', 'homemade', 'missing food', 'not there'],
    answer: 'In Nutrition, press Add food and switch to the Custom food tab. Type the name and its calories, protein, carbs and fat.', to: '/nutrition', label: 'Open Nutrition' },
  { id: 'edit-food', keys: ['edit food', 'delete food', 'remove food', 'wrong entry', 'change entry', 'undo', 'mistake'],
    answer: 'In Nutrition, find the entry in today’s log and use the pencil to edit it or the bin to delete it. Use the arrows at the top to go to another day.', to: '/nutrition', label: 'Open Nutrition' },
  { id: 'meal-ideas', keys: ['meal idea', 'what to eat', 'what should i eat', 'suggest meal', 'recipe', 'hungry', 'food idea'],
    answer: 'Meal ideas gives you three meals that fit what’s left of today’s calories and protein. Pick breakfast, lunch, dinner or snack, then press Get ideas. You can log one with a tap.', to: '/meals', label: 'Open Meal ideas' },
  { id: 'workout', keys: ['log workout', 'workout', 'exercise', 'gym', 'sets', 'reps', 'lift', 'training', 'bench', 'squat'],
    answer: 'Open Workouts and press Log workout. Add exercises from the library, then the sets, reps and weight for each.', to: '/workouts', label: 'Open Workouts' },
  { id: 'records', keys: ['personal record', 'pr', 'best lift', 'max', 'strongest', 'history of exercise'],
    answer: 'Your personal records and weekly stats are on the Workouts page, below your recent sessions.', to: '/workouts', label: 'Open Workouts' },
  { id: 'plan', keys: ['plan', 'routine', 'schedule', 'split', 'template', 'weekly', 'program', 'today workout'],
    answer: 'Open Plans. Start from a template or press New plan to build your own, then press Set active. Your active plan shows today’s workout on the Dashboard.', to: '/plans', label: 'Open Plans' },
  { id: 'ai-plan', keys: ['generate plan', 'ai plan', 'plan with ai', 'make me a plan', 'plan generator', 'plan'],
    answer: 'In AI Coach, open the Generate plan tab. Pick your days and focus, and the AI drafts a plan you can edit before saving.', to: '/coach?tab=plan', label: 'Open plan generator' },
  { id: 'water', keys: ['water', 'drink', 'hydration', 'hydrate', 'thirsty', 'litre', 'liter', 'ml'],
    answer: 'Open Hydration and tap +150, +250 or +500 ml, or type your own amount. The ring shows how close you are to today’s goal.', to: '/hydration', label: 'Open Hydration' },
  { id: 'creatine', keys: ['creatine', 'water goal', 'how much water', 'daily goal water', 'water target'],
    answer: 'On Hydration, the Daily goal card suggests a goal from your weight. Turn on “I take creatine” to add about 750 ml, then press Use to set it.', to: '/hydration', label: 'Open Hydration' },
  { id: 'reminders', keys: ['reminder', 'remind', 'notification', 'notify', 'alert', 'missed workout'],
    answer: 'Turn on water reminders on the Hydration page, and the missed workout reminder on the Plans page. Both are also in Settings under App & reminders.', to: '/hydration', label: 'Open Hydration' },
  { id: 'weight', keys: ['weight', 'weigh', 'body', 'measurement', 'waist', 'chest', 'progress', 'kg', 'fat loss'],
    answer: 'Open Progress and press Add entry to log your weight and measurements. The chart shows your trend over a week, month or longer.', to: '/progress', label: 'Open Progress' },
  { id: 'compare', keys: ['compare', 'last week', 'last month', 'difference', 'better than', 'two periods', 'improve'],
    answer: 'On Progress, scroll to Compare two periods. Choose this week against last week, this month against last month, or your own dates.', to: '/progress', label: 'Open Progress' },
  { id: 'coach', keys: ['coach', 'ai', 'ask ai', 'advice', 'question', 'chat', 'help me', 'tips', 'saved chat', 'old chat'],
    answer: 'Open AI Coach and type your question. It reads your own logs. Your chats are saved on the left, so you can reopen or delete them.', to: '/coach', label: 'Open AI Coach' },
  { id: 'dashboard', keys: ['dashboard', 'home', 'today', 'summary', 'overview', 'calendar', 'heatmap'],
    answer: 'The Dashboard shows today’s calories, protein and water, today’s workout, your logging calendar and the last 7 days.', to: '/dashboard', label: 'Open Dashboard' },
  { id: 'achievements', keys: ['xp', 'level', 'level up', 'badge', 'badges', 'achievement', 'streak', 'reward', 'points'],
    answer: 'You earn XP for every workout, new personal record, weigh-in, and day you log food, hit protein or reach your water goal. Your level, streak and badges are on the Achievements page.', to: '/achievements', label: 'Open Achievements' },
  { id: 'timer', keys: ['rest timer', 'timer', 'rest between sets', 'rest time', 'stopwatch'],
    answer: 'The rest timer is on the Plans page and inside the Log workout form. Pick 60, 90, 120 or 180 seconds and it beeps when rest is over.', to: '/plans', label: 'Open Plans' },
  { id: 'suggestions', keys: ['suggest', 'suggestion', 'feedback', 'idea', 'feature request', 'report', 'bug', 'problem', 'complaint'],
    answer: 'Send ideas or report a problem on the Suggestions page. The team reads every one.', to: '/suggestions', label: 'Open Suggestions' },
  { id: 'targets', keys: ['target', 'goal calories', 'protein target', 'macro', 'carbs', 'change goal', 'tdee', 'bmr', 'bmi'],
    answer: 'Your calorie, protein, carb and fat targets are in Settings under Targets. You can see how they were worked out and set your own.', to: '/settings?tab=targets', label: 'Open Targets' },
  { id: 'profile', keys: ['profile', 'age', 'height', 'name', 'diet preference', 'vegetarian', 'vegan', 'activity level', 'experience', 'my goal', 'diet'],
    answer: 'Edit your age, height, weight, goal and diet preference in Settings under Profile. Saving updates your targets too.', to: '/settings', label: 'Open Profile' },
  { id: 'password', keys: ['password', 'change password', 'forgot', 'reset password', 'account', 'email'],
    answer: 'To change your password, go to Settings, then Account. If you forget it, use Forgot password? on the login page and we’ll email you a link.', to: '/settings?tab=account', label: 'Open Account' },
  { id: 'export', keys: ['export', 'download', 'pdf', 'my data', 'backup', 'save my data', 'copy of my data', 'monthly email', 'monthly report'],
    answer: 'In Settings, open Account. Press Download PDF for everything you’ve logged, or turn on the monthly email to get each month’s PDF on its last day.', to: '/settings?tab=account', label: 'Open Account' },
  { id: 'install', keys: ['install', 'app', 'phone', 'home screen', 'pwa', 'mobile'],
    answer: 'You can install LIFTR like an app. In Settings, open App & reminders for the steps on your computer or phone.', to: '/settings?tab=app', label: 'Open App settings' },
  { id: 'extension', keys: ['extension', 'chrome', 'toolbar', 'browser'],
    answer: 'The Chrome extension logs water and food from your toolbar. The steps to add it are in Settings under App & reminders.', to: '/settings?tab=app', label: 'Open App settings' },
  { id: 'theme', keys: ['dark', 'light', 'theme', 'night mode', 'colour', 'color'],
    answer: 'Switch between light and dark mode with the moon or sun button at the top of the menu, next to the LIFTR logo.' },
  { id: 'logout', keys: ['log out', 'logout', 'sign out', 'signout', 'exit'],
    answer: 'Your name is at the bottom of the menu. Press the arrow next to it to log out.' },
  { id: 'admin', keys: ['admin', 'manage users', 'food list', 'add to food database'], adminOnly: true,
    answer: 'The Admin page shows app stats, lets you edit the shared food list, and make other users admins.', to: '/admin', label: 'Open Admin' },
]

export const STARTERS = ['Log a meal', 'Add water', 'Log a workout', 'Track my weight', 'Change my targets', 'Ask the AI coach']

const GREETING = /^(hi|hello|hey|hii+|yo|namaste|good (morning|evening|afternoon))\b/
const THANKS = /\b(thanks|thank you|thx|ok|okay|cool|great)\b/

const normalize = (s) => s.toLowerCase().replace(/[^a-z0-9\s]/g, ' ').replace(/\s+/g, ' ').trim()

/** Very small stemmer: "workouts" -> "workout", "logging" -> "logg". Enough for matching. */
const stem = (w) => w.replace(/(ing|es|s)$/, '')

/**
 * Score each topic: a keyword phrase found in the question scores by its
 * number of words (so "custom food" beats "food"); single words also match
 * on their stem. Returns the best topic, or null if nothing matched.
 */
export function findTopic(question, { isAdmin = false } = {}) {
  const stemmed = normalize(question).split(' ').map(stem)
  const q = stemmed.join(' ')
  const words = new Set(stemmed)
  let best = null
  let bestScore = 0
  for (const t of TOPICS) {
    if (t.adminOnly && !isAdmin) continue
    let score = 0
    for (const k of t.keys) {
      const parts = k.split(' ').map(stem)
      const hit = parts.length > 1 ? ` ${q} `.includes(` ${parts.join(' ')} `) : words.has(parts[0])
      if (hit) score += parts.length * 2 + (parts.length > 1 ? 1 : 0)
    }
    if (score > bestScore) {
      best = t
      bestScore = score
    }
  }
  return best
}

/** Turns a question into a reply: { text, to?, label? }. */
export function answer(question, opts) {
  const q = normalize(question)
  if (!q) return { text: 'Ask me where to find something, like “how do I log water?”' }
  const topic = findTopic(question, opts)
  if (topic) return { text: topic.answer, to: topic.to, label: topic.label }
  if (GREETING.test(q)) return { text: 'Hi! I can show you where things are in LIFTR. What do you want to do?' }
  if (THANKS.test(q)) return { text: 'Happy to help. Ask me anything else about the site.' }
  return {
    text: 'I only know my way around this site, and I didn’t catch that one. Try asking about food, water, workouts, plans, weight, the AI coach or settings.',
  }
}
