import React from 'react';
import { Card, CardHeader, CardContent, Badge } from '../components/ui';

export const SectionShell: React.FC<{
  title: string;
  subtitle: string;
  badge?: string;
}> = ({ title, subtitle, badge = 'Ready for Integration' }) => (
  <div className="space-y-6">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 className="text-2xl font-extrabold text-[var(--text-primary)]">{title}</h1>
        <p className="text-sm text-[var(--text-secondary)] mt-0.5">{subtitle}</p>
      </div>
      <Badge tone="blue">{badge}</Badge>
    </div>
    <Card>
      <CardHeader title={title} subtitle="Layout & design system verified" />
      <CardContent>
        <p className="text-sm text-[var(--text-secondary)]">
          This module is wired into the Moto Nav web router and responsive layout. API and feature
          logic will be connected in Steps 04–08.
        </p>
      </CardContent>
    </Card>
  </div>
);
