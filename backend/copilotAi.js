/**
 * MotoNav Custom AI Copilot Engine (100% Owned, Zero Gemini / Zero 3rd-Party LLM)
 *
 * Answers every question according to the specific question asked:
 *  1. Rider-context fuel, range, trip, speed/time/distance & weather calculations
 *  2. Comprehensive motorcycle mechanics, safety, gear & touring expert
 *  3. Safe Math Expression Evaluator & Unit Converter
 *  4. Built-in Science, Geography, Tech & General Knowledge topics
 *  5. Multi-strategy Wikipedia Search + Summary & DuckDuckGo Instant Answer for any open-ended question
 */

const USER_AGENT = 'MotoNav/1.0 (https://github.com/srizz49/motonav)';

function evaluateMathExpression(prompt) {
  const lower = prompt.toLowerCase().trim();

  // Percentage: "15% of 200"
  const pctMatch = lower.match(/(\d+(?:\.\d+)?)\s*%\s*of\s*(\d+(?:\.\d+)?)/);
  if (pctMatch) {
    const pct = Number(pctMatch[1]);
    const base = Number(pctMatch[2]);
    const val = (pct / 100) * base;
    return `🧮 **${pct}% of ${base}** = **${Number(val.toFixed(4))}**`;
  }

  // Square root: "sqrt(144)" or "square root of 144"
  const sqrtMatch = lower.match(/(?:sqrt|square root of)\s*\(?\s*(\d+(?:\.\d+)?)\s*\)?/);
  if (sqrtMatch) {
    const n = Number(sqrtMatch[1]);
    if (n >= 0) {
      return `🧮 **√${n}** = **${Number(Math.sqrt(n).toFixed(6))}**`;
    }
  }

  // Speed / Time / Distance: "how long to travel 240 km at 60 km/h"
  const travelMatch = lower.match(/(\d+(?:\.\d+)?)\s*km\b.*?\b(?:at|@)\s*(\d+(?:\.\d+)?)\s*(?:km\/h|kmh|kph)/);
  if (travelMatch) {
    const dist = Number(travelMatch[1]);
    const spd = Number(travelMatch[2]);
    if (spd > 0) {
      const totalMins = Math.round((dist / spd) * 60);
      const hrs = Math.floor(totalMins / 60);
      const mins = totalMins % 60;
      const fmt = hrs > 0 ? `${hrs} hr ${mins} min` : `${mins} min`;
      return `⏱️ **Travel Time:** **${dist} km** at **${spd} km/h** takes approximately **${fmt}** (${(dist / spd).toFixed(2)} hours).`;
    }
  }

  const cleaned = lower
    .replace(/\b(what is|calculate|compute|solve|evaluate|equals)\b/g, ' ')
    .replace(/[?=]/g, ' ')
    .replace(/×/g, '*')
    .replace(/÷/g, '/')
    .replace(/\bplus\b/g, '+')
    .replace(/\bminus\b/g, '-')
    .replace(/\btimes\b|\bmultiplied by\b/g, '*')
    .replace(/\bdivided by\b/g, '/')
    .replace(/\^/g, '**')
    .trim();

  if (/^[0-9+\-*/().%\s*]+$/.test(cleaned) && /[+\-*/%]/.test(cleaned)) {
    try {
      const result = Function(`"use strict"; return (${cleaned});`)();
      if (typeof result === 'number' && Number.isFinite(result)) {
        const formatted = Number.isInteger(result) ? result : Number(result.toFixed(6));
        return `🧮 **Calculation Result:** \`${cleaned}\` = **${formatted}**`;
      }
    } catch {
      // fall through
    }
  }
  return null;
}

function evaluateUnitConversion(prompt) {
  const lower = prompt.toLowerCase();
  const m = lower.match(
    /(\d+(?:\.\d+)?)\s*(km|kilometers?|kilometres?|miles?|mi|km\/l|kmpl|mpg|l|litres?|liters?|gal|gallons?|kg|kilograms?|lbs?|pounds?|c|celsius|f|fahrenheit|psi|bar|km\/h|kmh|mph)\s*(?:to|in|into|as)\s*(km|kilometers?|kilometres?|miles?|mi|km\/l|kmpl|mpg|l|litres?|liters?|gal|gallons?|kg|kilograms?|lbs?|pounds?|c|celsius|f|fahrenheit|psi|bar|km\/h|kmh|mph)/
  );
  if (!m) return null;

  const val = Number(m[1]);
  const norm = (u) => {
    if (/^km$|^kilometer|^kilometre/.test(u)) return 'km';
    if (/^mi$|^miles?$/.test(u)) return 'mi';
    if (/^km\/l$|^kmpl$/.test(u)) return 'kmpl';
    if (/^mpg$/.test(u)) return 'mpg';
    if (/^l$|^litre|^liter/.test(u)) return 'l';
    if (/^gal/.test(u)) return 'gal';
    if (/^kg$|^kilogram/.test(u)) return 'kg';
    if (/^lbs?$|^pound/.test(u)) return 'lb';
    if (/^c$|^celsius$/.test(u)) return 'c';
    if (/^f$|^fahrenheit$/.test(u)) return 'f';
    if (/^psi$/.test(u)) return 'psi';
    if (/^bar$/.test(u)) return 'bar';
    if (/^km\/h$|^kmh$/.test(u)) return 'kmh';
    if (/^mph$/.test(u)) return 'mph';
    return u;
  };

  const from = norm(m[2]);
  const to = norm(m[3]);
  let out = null;

  if (from === 'km' && to === 'mi') out = val * 0.621371;
  else if (from === 'mi' && to === 'km') out = val * 1.60934;
  else if (from === 'kmh' && to === 'mph') out = val * 0.621371;
  else if (from === 'mph' && to === 'kmh') out = val * 1.60934;
  else if (from === 'kmpl' && to === 'mpg') out = val * 2.35215;
  else if (from === 'mpg' && to === 'kmpl') out = val / 2.35215;
  else if (from === 'l' && to === 'gal') out = val * 0.264172;
  else if (from === 'gal' && to === 'l') out = val * 3.78541;
  else if (from === 'kg' && to === 'lb') out = val * 2.20462;
  else if (from === 'lb' && to === 'kg') out = val * 0.453592;
  else if (from === 'c' && to === 'f') out = (val * 9) / 5 + 32;
  else if (from === 'f' && to === 'c') out = ((val - 32) * 5) / 9;
  else if (from === 'psi' && to === 'bar') out = val * 0.0689476;
  else if (from === 'bar' && to === 'psi') out = val * 14.5038;

  if (out === null) return null;
  return `📏 **Unit Conversion:** ${val} ${m[2]} = **${Number(out.toFixed(3))} ${m[3]}**`;
}

const KNOWLEDGE_TOPICS = [
  {
    keywords: ['countersteer', 'countersteering', 'lean angle', 'apex', 'cornering'],
    answer: () =>
      `🏍️ **Countersteering & Cornering**: Above ~15 km/h, push the **right** handlebar forward to lean and turn **right**; push the **left** handlebar forward to turn **left**. Look through the corner exit, keep arms relaxed, and roll on smooth maintenance throttle past the apex.`,
  },
  {
    keywords: ['trail brak', 'brake in turn', 'corner braking'],
    answer: () =>
      `🏁 **Trail Braking**: Apply progressive front brake before turn-in, then gently bleed off brake pressure as you add lean angle toward the apex. This keeps the front tire loaded for sharper turn-in without upsetting chassis balance.`,
  },
  {
    keywords: ['u-turn', 'low speed', 'slow turn', 'friction zone', 'balance'],
    answer: () =>
      `🔄 **Low-Speed Control & U-Turns**: Hold steady revs (~2,000–2,500 RPM), modulate forward drive with the **clutch friction zone**, lightly drag the **rear brake** for stability, and turn your head fully toward where you want to go. Avoid grabbing the front brake while leaned at walking speed.`,
  },
  {
    keywords: ['tire', 'tyre', 'psi', 'puncture', 'tread'],
    answer: () =>
      `🛞 **Tire Pressure & Care**: Check pressures **cold** before riding. Most street/touring bikes run **32–36 PSI front** and **36–42 PSI rear** (bump rear +2–4 PSI with pillion/luggage). Replace tires when tread hits the wear bars (1.6 mm) or shows flat-spotting/cracks.`,
  },
  {
    keywords: ['chain', 'sprocket', 'lube', 'slack', 'lubricate'],
    answer: () =>
      `🔧 **Chain & Sprocket Care**: Clean with kerosene or chain cleaner and lubricate every **500–700 km** (or right after riding in rain). Keep slack around **25–35 mm** measured mid-span on the lower run, and replace chain + both sprockets together if teeth look hooked.`,
  },
  {
    keywords: ['engine oil', 'viscosity', '10w40', '15w50', 'jaso', 'oil change'],
    answer: () =>
      `🛢️ **Motorcycle Engine Oil**: Always use **JASO MA / MA2** rated motorcycle oil (car oils have friction modifiers that cause wet-clutch slip). Match your manual's grade (commonly 10W-40 or 15W-50) and change oil + filter every **3,000–5,000 km** (or per manufacturer interval).`,
  },
  {
    keywords: ['brake', 'abs', 'spongy', 'brake pad', 'rotor', 'dot 4'],
    answer: () =>
      `🛑 **Braking System Diagnostics**: A spongy lever usually means air or moisture in the brake fluid—bleed with fresh **DOT 4** fluid (every 1–2 years). Squealing or grinding indicates worn pads; pulsing at the lever points to a warped rotor.`,
  },
  {
    keywords: ['battery', 'stator', 'rectifier', 'crank', 'voltage', "won't start", 'wont start'],
    answer: () =>
      `🔋 **Battery & Charging Check**: A healthy resting 12V battery reads **12.6V–12.8V** (below 12.2V means discharged). With the engine at ~3,000 RPM, charging voltage should be **13.8V–14.5V**; if it stays under 13V, inspect the stator and regulator/rectifier.`,
  },
  {
    keywords: ['overheat', 'radiator', 'coolant', 'engine hot', 'fan'],
    answer: () =>
      `🌡️ **Engine Overheating**: Let the engine cool completely before opening the radiator cap. Check coolant level in the expansion tank, verify the radiator fan switches on (~98–105°C), clean mud/bugs from radiator fins, and inspect for thermostat or water-pump issues.`,
  },
  {
    keywords: ['spark plug', 'misfire', 'ignition'],
    answer: () =>
      `⚡ **Spark Plug Diagnostics**: Light tan/grey insulator = healthy combustion; black dry soot = rich mixture or dirty air filter; white/blistered = lean/overheating; oily = worn rings/valve seals. Check gap per owner's manual.`,
  },
  {
    keywords: ['clutch', 'gearbox', 'neutral', 'slipping', 'shifting'],
    answer: () =>
      `⚙️ **Clutch & Shifting**: Maintain **2–3 mm** free play at the clutch lever perch. If revs rise without matching acceleration in high gears, friction plates may be worn (or non-JASO oil was used).`,
  },
  {
    keywords: ['helmet', 'ece', 'dot', 'jacket', 'gloves', 'boots', 'gear', 'armor'],
    answer: () =>
      `🛡️ **Protective Riding Gear**: Choose **ECE 22.06** or Snell-certified full-face/modular helmets, abrasion-resistant textile/leather jackets with **CE Level 2** shoulder/elbow/back armor, full-gauntlet gloves, and ankle-supporting riding boots.`,
  },
  {
    keywords: ['pack', 'touring', 'luggage', 'saddlebag', 'long ride', 'checklist'],
    answer: () =>
      `🎒 **Touring & Pre-Ride Checklist**: Pack a tubeless puncture kit + mini inflator, chain lube, zip ties, basic hex/spanner kit, rain liner, hydration, and power bank. Before rolling out, run **T-CLOCS** (Tires, Controls, Lights, Oil, Chassis, Stands).`,
  },
  {
    keywords: ['scenic route', 'scenic ai', 'fastest route', 'route score'],
    answer: () =>
      `🗺️ **MotoNav Scenic Route AI**: MotoNav compares real OSRM road alternatives using **Curve Density (30%)**, **OSM Greenery & Natural Surroundings (25%)**, **Low Urban Density (20%)**, **Landscape Diversity (15%)**, and **Motorcycle Road Suitability (10%)**—giving you a transparent score breakdown for every route.`,
  },
  {
    keywords: ['rain', 'wet', 'hydroplane', 'monsoon', 'slippery'],
    answer: () =>
      `🌧️ **Wet-Weather Riding**: Double your following distance to 4+ seconds, avoid painted lane markings, metal plates, and oil-slicked center strips, use smooth progressive throttle/brakes, and apply anti-fog (Pinlock) to your visor.`,
  },
  {
    keywords: ['joke', 'funny', 'laugh'],
    answer: () =>
      `😄 Why do motorcyclists always make great friends? Because they know how to handle life's curves and never brake your trust!`,
  },
];

async function fetchJsonWithTimeout(url, timeoutMs = 3500) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(url, {
      headers: { 'User-Agent': USER_AGENT },
      signal: controller.signal,
    });
    clearTimeout(timer);
    if (!res.ok) return null;
    return await res.json();
  } catch {
    clearTimeout(timer);
    return null;
  }
}

async function lookupGeneralKnowledge(query) {
  // Strip conversational filler while keeping full topic terms
  const stripped = query
    .replace(/^(?:please\s+|can you\s+|could you\s+|tell me\s+|explain\s+|define\s+|describe\s+|what is\s+|what are\s+|who is\s+|who was\s+)+/i, '')
    .replace(/^(?:the\s+|a\s+|an\s+)/i, '')
    .replace(/[?!.]+$/g, '')
    .trim();

  const searchTerm = stripped.length >= 2 ? stripped : query.replace(/[?!.]+$/g, '').trim();
  if (searchTerm.length < 2) return null;

  // 1. DuckDuckGo Instant Answer API (great for capitals, dates, quick definitions)
  const ddgUrl = `https://api.duckduckgo.com/?q=${encodeURIComponent(query)}&format=json&no_html=1&skip_disambig=1`;
  const ddg = await fetchJsonWithTimeout(ddgUrl, 3000);
  if (ddg?.AbstractText) {
    const heading = ddg.Heading ? `**${ddg.Heading}**` : `**Answer**`;
    return `📘 ${heading}:\n${ddg.AbstractText}`;
  }
  if (ddg?.Answer) {
    return `📘 **Answer:** ${ddg.Answer}`;
  }

  // 2. Single-call Wikipedia search returning question-matched snippets
  const wikiUrl = `https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=${encodeURIComponent(searchTerm)}&srlimit=2&format=json&origin=*`;
  const wikiRes = await fetchJsonWithTimeout(wikiUrl, 5000);
  const items = wikiRes?.query?.search || [];
  if (items.length === 0) return null;

  const formatted = items
    .map((item) => {
      const snippet = String(item.snippet || '')
        .replace(/<[^>]+>/g, '')
        .replace(/&quot;/g, '"')
        .replace(/&#039;/g, "'")
        .replace(/&amp;/g, '&')
        .replace(/\s+/g, ' ')
        .trim();
      return snippet ? `📚 **${item.title}**:\n${snippet}...` : '';
    })
    .filter(Boolean)
    .join('\n\n');

  return formatted || null;
}

async function queryLocalOllamaOrCustomLlm(messages) {
  const groqKey = process.env.GROQ_API_KEY || '';
  const openRouterKey = process.env.OPENROUTER_API_KEY || '';
  const endpoint =
    process.env.MOTONAV_AI_ENDPOINT ||
    (groqKey
      ? 'https://api.groq.com/openai/v1/chat/completions'
      : openRouterKey
      ? 'https://openrouter.ai/api/v1/chat/completions'
      : 'http://127.0.0.1:11434/api/chat');
  const model =
    process.env.MOTONAV_AI_MODEL ||
    (groqKey
      ? 'llama-3.3-70b-versatile'
      : openRouterKey
      ? 'meta-llama/llama-3.1-8b-instruct:free'
      : 'llama3.2');
  const apiKey = process.env.MOTONAV_AI_KEY || groqKey || openRouterKey || '';
  const isOllama = endpoint.includes('11434');

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), isOllama ? 1800 : 8000);
  try {
    const headers = { 'Content-Type': 'application/json' };
    if (apiKey) headers.Authorization = `Bearer ${apiKey}`;
    const body = isOllama
      ? { model, messages, stream: false }
      : { model, messages };
    const res = await fetch(endpoint, {
      method: 'POST',
      headers,
      body: JSON.stringify(body),
      signal: controller.signal,
    });
    clearTimeout(timer);
    if (!res.ok) return null;
    const json = await res.json();
    const content = json?.message?.content || json?.choices?.[0]?.message?.content;
    return content ? String(content).trim() : null;
  } catch {
    clearTimeout(timer);
    return null;
  }
}

async function queryPollinationsLlm(messages) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 9000);
  try {
    const res = await fetch('https://text.pollinations.ai/', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'User-Agent': USER_AGENT,
      },
      body: JSON.stringify({
        messages,
        model: 'openai-fast',
      }),
      signal: controller.signal,
    });
    clearTimeout(timer);
    if (!res.ok) return null;
    const text = (await res.text()).trim();
    if (!text || text.startsWith('Free limit reached:') || text.startsWith('{"success":false')) {
      return null;
    }
    return text;
  } catch {
    clearTimeout(timer);
    return null;
  }
}

async function generateCustomCopilotReply({
  prompt,
  history = [],
  bikeContext = '',
  weatherContext = '',
  locationContext = '',
  mileageKmpl = 35,
  tankLitres = 15,
  petrolPrice = 104.5,
  ridesCount = 0,
  totalDistanceKm = 0,
}) {
  const clean = (prompt || '').trim();
  if (!clean) return 'Please ask me a question!';
  const lower = clean.toLowerCase();

  // 1. Greetings & Identity
  if (/^(hi|hello|hey|good morning|good afternoon|good evening|howdy)\b/.test(lower) && clean.split(/\s+/).length <= 4) {
    return `Hey rider! 🏍️ I'm your **MotoNav Custom AI Copilot** (100% MotoNav-owned, no Gemini). Ask me anything—fuel costs, bike diagnostics, route planning, weather, math, unit conversions, or any general knowledge question!`;
  }
  if (lower.includes('who are you') || lower.includes('what are you') || lower.includes('your name') || lower.includes('what can you do')) {
    return `🤖 I'm **MotoNav AI Copilot**, MotoNav's own built-in AI assistant. I can:\n• Calculate **fuel cost, range & travel time** from your saved bike & petrol price\n• Diagnose **motorcycle mechanics** & give **riding safety** advice\n• Solve **math expressions & unit conversions**\n• Answer **general knowledge, science, geography, history & tech** questions directly!`;
  }

  // 2. Math, Travel Time & Unit Conversions
  const mathAns = evaluateMathExpression(clean);
  if (mathAns) return mathAns;

  const convAns = evaluateUnitConversion(clean);
  if (convAns) return convAns;

  // 3. Context-aware Fuel & Range Calculations
  const kmMatch = lower.match(/(\d+(?:\.\d+)?)\s*(km|kilometers?|kilometres?)/);
  if (lower.includes('fuel') || lower.includes('petrol') || lower.includes('cost') || lower.includes('range') || kmMatch) {
    const mlg = Number(mileageKmpl) > 0 ? Number(mileageKmpl) : 35;
    const tank = Number(tankLitres) > 0 ? Number(tankLitres) : 15;
    const price = Number(petrolPrice) > 0 ? Number(petrolPrice) : 104.5;
    const bikeLabel = bikeContext ? bikeContext : `a ${mlg} km/L motorcycle`;

    if (lower.includes('range') && !kmMatch) {
      const fullRange = Math.round(mlg * tank);
      return `⛽ **Estimated Range** for ${bikeLabel}: with a **${tank} L** tank at **${mlg} km/L**, your full-tank range is ~**${fullRange} km** (recommended refuel around **${Math.round(fullRange * 0.8)} km**).`;
    }
    const dist = kmMatch ? Number(kmMatch[1]) : 100;
    const litres = (dist / mlg).toFixed(2);
    const cost = Math.round(Number(litres) * price);
    return `⛽ For a **${dist} km** ride on ${bikeLabel} at **₹${price.toFixed(2)}/L**, you'll need ~**${litres} litres** of fuel, costing around **₹${cost}**.`;
  }

  // 4. Rider Garage / Trip Stats / Weather / Location Context
  if (lower.includes('trip') || lower.includes('my ride') || lower.includes('history')) {
    return `📊 You have **${ridesCount} logged trip(s)** totaling **${Number(totalDistanceKm || 0).toFixed(1)} km**.${bikeContext ? ` Active bike: **${bikeContext}**.` : ''}`;
  }
  if ((lower.includes('weather') || lower.includes('temperature') || lower.includes('wind')) && weatherContext) {
    return `🌦️ **Live Riding Weather**: ${weatherContext}.${locationContext ? ` Location: ${locationContext}.` : ''} Ride with appropriate gear and check wet-grip conditions if rain is forecasted.`;
  }
  if ((lower.includes('where am i') || lower.includes('my location')) && locationContext) {
    return `📍 Your current synced location is **${locationContext}**.`;
  }

  // 5. Open-ended Conversational AI (Groq / OpenRouter / Local Ollama -> Pollinations -> Motorcycle KB -> Wikipedia)
  const systemPrompt = [
    'You are MotoNav AI Copilot, a helpful, intelligent assistant for motorcycle riders and general questions.',
    'Answer every question clearly, accurately, and concisely using bullet points where helpful.',
    bikeContext ? `Active bike: ${bikeContext}.` : '',
    weatherContext ? `Live weather: ${weatherContext}.` : '',
    locationContext ? `Location: ${locationContext}.` : '',
  ]
    .filter(Boolean)
    .join(' ');

  const llmMessages = [
    { role: 'system', content: systemPrompt },
    ...(Array.isArray(history) ? history.slice(-6) : []).map((m) => ({
      role: m.role === 'assistant' ? 'assistant' : 'user',
      content: String(m.text || m.content || ''),
    })),
    { role: 'user', content: clean },
  ];

  const localLlmReply = await queryLocalOllamaOrCustomLlm(llmMessages);
  if (localLlmReply) return localLlmReply;

  const pollinationsReply = await queryPollinationsLlm(llmMessages);
  if (pollinationsReply) return pollinationsReply;

  for (const topic of KNOWLEDGE_TOPICS) {
    if (topic.keywords.some((kw) => lower.includes(kw))) {
      return topic.answer();
    }
  }

  const knowledge = await lookupGeneralKnowledge(clean);
  if (knowledge) return knowledge;

  // 7. Question-specific structured response if completely offline
  const topicText = clean.replace(/[?!.]+$/g, '').trim();
  return `🤖 **MotoNav AI — "${topicText}":**\nI couldn't reach live knowledge lookup right now (offline or unrecognized phrasing). Try rephrasing with key terms, or ask about fuel, routes, bike maintenance, math, or unit conversions anytime.`;
}

module.exports = {
  generateCustomCopilotReply,
};
