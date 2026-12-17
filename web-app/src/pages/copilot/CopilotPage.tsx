import React, { useEffect, useState } from 'react';
import { Bot, Send, Sparkles, User as UserIcon } from 'lucide-react';
import { Badge, Button, Card, CardContent } from '../../components/ui';
import { useAuth } from '../../store/AuthContext';
import { bikeService } from '../../services/bikeService';
import { fuelService, rideService } from '../../services/rideService';
import { apiClient, unwrapApiResponse } from '../../services/apiClient';
import type { ApiResponse, Bike, RideHistory } from '../../types/models';

interface ChatMsg {
  id: string;
  role: 'user' | 'assistant';
  text: string;
}

export const CopilotPage: React.FC = () => {
  const { user } = useAuth();
  const [bikes, setBikes] = useState<Bike[]>([]);
  const [rides, setRides] = useState<RideHistory[]>([]);
  const [petrolPrice, setPetrolPrice] = useState<number>(104.5);

  const [messages, setMessages] = useState<ChatMsg[]>([
    {
      id: 'welcome',
      role: 'assistant',
      text: `Hey ${user?.name || 'Rider'}! I'm your MotoNav AI Copilot. Ask me about fuel calculations for your saved bike, trip stats, riding safety, tire pressure, or scenic route planning.`,
    },
  ]);
  const [input, setInput] = useState('');
  const [isThinking, setIsThinking] = useState(false);

  useEffect(() => {
    if (!user?.id) return;
    bikeService.getBikes(user.id).then(setBikes).catch(() => {});
    rideService.getRides(user.id).then(setRides).catch(() => {});
    fuelService
      .getFuelData()
      .then((d) => setPetrolPrice(d.petrolPrice))
      .catch(() => {});
  }, [user?.id]);

  const primaryBike = bikes.find((b) => b.isDefault) || bikes[0] || null;

  const generateDirectFallbackResponse = async (prompt: string): Promise<string> => {
    const clean = prompt.trim();
    const lower = clean.toLowerCase();

    // 1. Math & percentages
    const pctMatch = lower.match(/(\d+(?:\.\d+)?)\s*%\s*of\s*(\d+(?:\.\d+)?)/);
    if (pctMatch) {
      const val = (Number(pctMatch[1]) / 100) * Number(pctMatch[2]);
      return `🧮 **${pctMatch[1]}% of ${pctMatch[2]}** = **${Number(val.toFixed(4))}**`;
    }
    const mathClean = lower
      .replace(/\b(what is|calculate|compute|solve|evaluate|equals)\b/g, ' ')
      .replace(/[?=]/g, ' ')
      .replace(/×/g, '*')
      .replace(/÷/g, '/')
      .trim();
    if (/^[0-9+\-*/().%\s*]+$/.test(mathClean) && /[+\-*/%]/.test(mathClean)) {
      try {
        const res = Function(`"use strict"; return (${mathClean});`)();
        if (typeof res === 'number' && Number.isFinite(res)) {
          return `🧮 **Calculation Result:** \`${mathClean}\` = **${Number.isInteger(res) ? res : Number(res.toFixed(4))}**`;
        }
      } catch {
        // ignore
      }
    }

    // 2. Fuel & rider context
    const kmMatch = lower.match(/(\d+(?:\.\d+)?)\s*km/);
    if (lower.includes('fuel') || lower.includes('petrol') || lower.includes('cost') || kmMatch) {
      const dist = kmMatch ? Number(kmMatch[1]) : 100;
      const mlg = primaryBike?.mileageKmpl || 35;
      const litres = (dist / mlg).toFixed(2);
      const cost = Math.round(Number(litres) * petrolPrice);
      const bikeLabel = primaryBike
        ? `${primaryBike.make} ${primaryBike.model} (${mlg} km/L)`
        : `a baseline 35 km/L motorcycle`;
      return `⛽ For a **${dist} km** ride on ${bikeLabel} at ₹${petrolPrice.toFixed(
        2
      )}/L, you will need approximately **${litres} litres** of fuel, costing around **₹${cost}**.`;
    }
    if (lower.includes('bike') || lower.includes('garage') || lower.includes('mileage')) {
      if (bikes.length === 0) {
        return 'Your Garage currently has no bikes saved. Add your motorcycle in the My Garage tab so I can tailor fuel and range advice to your exact bike!';
      }
      return `You have ${bikes.length} bike(s) in your garage. Primary bike: **${primaryBike?.make} ${primaryBike?.model}** (${primaryBike?.mileageKmpl} km/L, ${primaryBike?.fuelTankCapacityLitres} L tank, ~${Math.round(
        (primaryBike?.mileageKmpl || 30) * (primaryBike?.fuelTankCapacityLitres || 15)
      )} km full-tank range).`;
    }
    if (lower.includes('trip') || lower.includes('ride') || lower.includes('history')) {
      const totalKm = rides.reduce((s, r) => s + r.distanceKm, 0);
      return `You have **${rides.length} completed trip(s)** logged in MotoNav totaling **${totalKm.toFixed(1)} km**.`;
    }
    if (lower.includes('tire') || lower.includes('tyre') || lower.includes('pressure')) {
      return 'For most mid-size touring motorcycles, cold tire pressure is typically **32–36 PSI front** and **36–42 PSI rear** (higher when riding with luggage or a pillion). Always check your swingarm sticker when tires are cold.';
    }
    if (lower.includes('rain') || lower.includes('wet') || lower.includes('weather')) {
      return 'In wet conditions: increase following distance to 4+ seconds, avoid painted road markings and metal manhole covers, keep throttle/braking inputs smooth, and wear high-visibility waterproof gear.';
    }
    if (lower.includes('scenic') || lower.includes('route') || lower.includes('curve')) {
      return 'Use the **Scenic Route AI** tab to compare OSRM road alternatives. MotoNav scores each route by curve density (bearing changes per km), open-road ratio, and detour efficiency so you get twisty, enjoyable rides without excessive detours.';
    }

    // 3. Free Conversational AI (openai-fast) -> Wikipedia fallback
    try {
      const llmRes = await fetch('https://text.pollinations.ai/', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          model: 'openai-fast',
          messages: [
            {
              role: 'system',
              content: `You are MotoNav AI Copilot. Be helpful, concise, and accurate.${
                primaryBike ? ` Active bike: ${primaryBike.make} ${primaryBike.model} (${primaryBike.mileageKmpl} km/L).` : ''
              }`,
            },
            ...messages.slice(-6).map((m) => ({ role: m.role, content: m.text })),
            { role: 'user', content: clean },
          ],
        }),
      });
      if (llmRes.ok) {
        const txt = (await llmRes.text()).trim();
        if (txt && !txt.startsWith('Free limit reached:') && !txt.startsWith('{"success":false')) {
          return txt;
        }
      }
    } catch {
      // fall through to Wikipedia
    }

    // 4. Direct CORS-enabled Wikipedia full-text search for any general question
    try {
      const stripped = clean
        .replace(/^(?:please\s+|can you\s+|could you\s+|tell me\s+|explain\s+|define\s+|describe\s+|what is\s+|what are\s+|who is\s+|who was\s+)+/i, '')
        .replace(/^(?:the\s+|a\s+|an\s+)/i, '')
        .replace(/[?!.]+$/g, '')
        .trim();
      const term = stripped.length >= 2 ? stripped : clean.replace(/[?!.]+$/g, '');
      const sRes = await fetch(
        `https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=${encodeURIComponent(term)}&srlimit=2&format=json&origin=*`
      );
      if (sRes.ok) {
        const sJson = await sRes.json();
        const items = (sJson?.query?.search || []) as { title?: string; snippet?: string }[];
        const formatted = items
          .map((item) => {
            const snippet = String(item.snippet || '')
              .replace(/<[^>]+>/g, '')
              .replace(/&quot;/g, '"')
              .replace(/&#039;/g, "'")
              .replace(/&amp;/g, '&')
              .replace(/\s+/g, ' ')
              .trim();
            return item.title && snippet ? `📚 **${item.title}**:\n${snippet}...` : '';
          })
          .filter(Boolean)
          .join('\n\n');
        if (formatted) return formatted;
      }
    } catch {
      // offline fallback below
    }

    return `🤖 **MotoNav AI:** I couldn't reach live knowledge lookup for "${clean}". Try checking your internet connection or asking about your bike, fuel, routes, or math!`;
  };

  const handleSend = async (textToSend?: string) => {
    const clean = (textToSend ?? input).trim();
    if (!clean || isThinking) return;

    const userMsg: ChatMsg = { id: String(Date.now()), role: 'user', text: clean };
    setMessages((prev) => [...prev, userMsg]);
    if (!textToSend) setInput('');
    setIsThinking(true);

    let replyText = '';
    try {
      const totalDist = rides.reduce((s, r) => s + r.distanceKm, 0);
      const { data } = await apiClient.post<ApiResponse<{ reply: string; engine: string }>>(
        '/api/copilot/chat',
        {
          prompt: clean,
          history: messages.slice(-6).map((m) => ({ role: m.role, text: m.text })),
          bikeContext: primaryBike
            ? `${primaryBike.make} ${primaryBike.model} (${primaryBike.mileageKmpl} km/L)`
            : '',
          mileageKmpl: primaryBike?.mileageKmpl || 35,
          tankLitres: primaryBike?.fuelTankCapacityLitres || 15,
          petrolPrice,
          ridesCount: rides.length,
          totalDistanceKm: totalDist,
        },
        { timeout: 8000 }
      );
      const unwrapped = unwrapApiResponse(data, 'Copilot error');
      replyText = unwrapped.reply;
    } catch {
      replyText = await generateDirectFallbackResponse(clean);
    }

    const reply: ChatMsg = {
      id: String(Date.now() + 1),
      role: 'assistant',
      text: replyText,
    };
    setMessages((prev) => [...prev, reply]);
    setIsThinking(false);
  };

  const quickPrompts = [
    'How much fuel for 150 km?',
    'What is my bike range?',
    'Show my trip stats',
    'Rain riding safety tips',
  ];

  return (
    <div className="space-y-4 max-w-4xl mx-auto">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold text-[var(--text-primary)]">MotoNav AI Copilot</h1>
          <p className="text-sm text-[var(--text-secondary)] mt-0.5">
            Context-aware assistant using your real Garage, Fuel &amp; Trip data
          </p>
        </div>
        <Badge tone="blue">
          <Sparkles className="w-3 h-3 mr-1" />
          {primaryBike ? `${primaryBike.make} ${primaryBike.model}` : 'Rider Context Active'}
        </Badge>
      </div>

      {/* Quick Prompts */}
      <div className="flex flex-wrap gap-2">
        {quickPrompts.map((p) => (
          <button
            key={p}
            onClick={() => handleSend(p)}
            className="px-3 py-1.5 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)] hover:border-[var(--accent)] text-xs text-[var(--text-secondary)] hover:text-[var(--text-primary)] transition-colors cursor-pointer"
          >
            {p}
          </button>
        ))}
      </div>

      {/* Chat Window */}
      <Card className="flex flex-col h-[520px]">
        <CardContent className="flex-1 overflow-y-auto pt-5 space-y-4">
          {messages.map((m) => (
            <div
              key={m.id}
              className={`flex items-start gap-3 ${
                m.role === 'user' ? 'flex-row-reverse' : ''
              }`}
            >
              <div
                className={`w-8 h-8 rounded-xl flex items-center justify-center shrink-0 ${
                  m.role === 'user'
                    ? 'bg-[var(--accent)] text-[var(--on-accent)] shadow-[var(--glow-shadow)]'
                    : 'bg-[var(--bg-elevated)] text-[var(--accent-bright)] border border-[var(--border-color)]'
                }`}
              >
                {m.role === 'user' ? (
                  <UserIcon className="w-4 h-4" />
                ) : (
                  <Bot className="w-4 h-4" />
                )}
              </div>
              <div
                className={`max-w-[80%] rounded-2xl px-4 py-3 text-sm leading-relaxed ${
                  m.role === 'user'
                    ? 'bg-[var(--accent)] text-[var(--on-accent)] shadow-[var(--glow-shadow)]'
                    : 'bg-[var(--bg-surface)] border border-[var(--border-color)] text-[var(--text-primary)]'
                }`}
              >
                {m.text}
              </div>
            </div>
          ))}
          {isThinking && (
            <p className="text-xs text-[var(--text-secondary)] pl-11">Copilot is thinking...</p>
          )}
        </CardContent>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            handleSend();
          }}
          className="p-4 border-t border-[var(--border-color)] flex items-center gap-2"
        >
          <input
            type="text"
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Ask anything about your ride, fuel, or motorcycle..."
            className="flex-1 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)] focus:border-[var(--accent)] px-4 py-2.5 text-sm text-[var(--text-primary)] placeholder-[var(--text-muted)] outline-none"
          />
          <Button type="submit" isLoading={isThinking} leftIcon={<Send className="w-4 h-4" />}>
            Send
          </Button>
        </form>
      </Card>
    </div>
  );
};
