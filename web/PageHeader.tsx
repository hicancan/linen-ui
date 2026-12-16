import type { ReactNode } from 'react';

interface PageHeaderProps {
  title: ReactNode;
  detail?: ReactNode;
  leading?: ReactNode;
  utilities?: ReactNode;
  scope?: ReactNode;
  actions?: ReactNode;
  navigation?: ReactNode;
  toolbar?: ReactNode;
  compact?: boolean;
  className?: string;
}

/**
 * Keep the page identity and its scope before the view switcher. Utilities
 * belong to the shell, actions to the current scope, tools to the view.
 * Responsive changes never remount inputs or reorder their tab stops.
 */
export function PageHeader({ title, detail, leading, utilities, scope, actions, navigation, toolbar, compact, className = '' }: PageHeaderProps) {
  return <header data-compact={compact || undefined} data-paired={actions && toolbar ? true : undefined} className={`linen-header ${className}`}>
    <div className="linen-header-main">
      <div className="linen-header-context">
        <div className="linen-header-title">
          {leading && <div className="linen-leading">{leading}</div>}
          <div className="linen-heading"><div>
            <h1>{title}</h1>
            {detail && <div className="linen-subtitle">{detail}</div>}
          </div></div>
          {utilities && <div className="linen-utilities">{utilities}</div>}
        </div>
        {scope && <div className="linen-scope">{scope}</div>}
      </div>
      {actions && <div className="linen-actions">{actions}</div>}
    </div>
    {(navigation || toolbar) && <div className="linen-header-navigation">
      {navigation}
      {toolbar && <div className="linen-toolbar">{toolbar}</div>}
    </div>}
  </header>;
}
