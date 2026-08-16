import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MarkdownRenderer } from './MarkdownRenderer';

describe('MarkdownRenderer', () => {
  it('renders headings and paragraphs as HTML', () => {
    render(<MarkdownRenderer content={'# Baggage Policy\n\nYou may carry two bags.'} />);
    expect(screen.getByRole('heading', { level: 1, name: 'Baggage Policy' })).toBeInTheDocument();
    expect(screen.getByText('You may carry two bags.')).toBeInTheDocument();
  });

  it('renders GFM tables', () => {
    const md = '| Item | Allowance |\n|------|-----------|\n| Checked | 2 bags |';
    render(<MarkdownRenderer content={md} />);
    expect(screen.getByRole('table')).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Allowance' })).toBeInTheDocument();
  });

  it('opens links safely in a new tab', () => {
    render(<MarkdownRenderer content={'[United](https://united.com)'} />);
    const link = screen.getByRole('link', { name: 'United' });
    expect(link).toHaveAttribute('target', '_blank');
    expect(link).toHaveAttribute('rel', expect.stringContaining('noopener'));
  });
});
